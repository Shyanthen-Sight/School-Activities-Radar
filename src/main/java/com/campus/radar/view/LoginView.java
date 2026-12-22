package com.campus.radar.view;

import com.campus.radar.auth.AuthResult;
import com.campus.radar.auth.Role;
import com.campus.radar.service.AuthService;
import com.campus.radar.util.DbUtil;

import java.util.Scanner;

/** 统一登录入口：选身份 → 输凭证 → 判别后绑定数据库账号再分发菜单。支持清屏与返回。 */
public class LoginView {
    private final AuthService authService = new AuthService();

    public void run(Scanner in) throws Exception {
        while (true) {
            // —— 身份选择页 ——
            Cli.clear();
            Cli.banner("校园活动雷达", "二课积分助手 · 统一登录");
            Cli.breadcrumb("登录");
            Cli.item("1", "管理员登录", "管理数据 / 活动 / 审核");
            Cli.item("2", "学生登录", "学号登录 · 查询 / 订阅 / 达标档案");
            Cli.item("0", "退出程序", "");
            Cli.footer("输入编号选择 · b 返回", "校园活动雷达 v1.0 · 未登录");

            String choice = Cli.cmd(in);
            if (choice == null) { Cli.clear(); Cli.info("输入结束，已退出"); return; }
            if (choice.equals("b") || choice.equals("0") || choice.equals("3")) {
                Cli.clear(); Cli.banner("再见"); Cli.ok("已安全退出"); System.out.println();
                return;
            }
            if (!choice.equals("1") && !choice.equals("2")) {
                Cli.err("身份只能选 1 或 2"); Cli.pause(in); continue;
            }
            int roleChoice = Integer.parseInt(choice);

            // —— 凭证页 ——
            Cli.clear();
            Cli.banner(roleChoice == 1 ? "管理员登录" : "学生登录", "请输入账号凭证");
            Cli.breadcrumb("登录", roleChoice == 1 ? "管理员" : "学生");
            if (roleChoice == 1) {
                Cli.info("管理员账号：admin / admin123");
            } else {
                Cli.info("学号即账号，密码为学号后 6 位（例如 232154101137 / 101137）");
            }
            System.out.println();
            System.out.print("    " + (roleChoice == 1 ? "用户名" : "学　号") + "：");
            String user = Cli.readLine(in);
            if (user == null) { Cli.err("输入结束，已退出"); return; }
            if (user.trim().equalsIgnoreCase("b")) continue; // 返回身份选择
            System.out.print("    密　码：");
            String pwd = Cli.readLine(in);
            if (pwd == null) { Cli.err("输入结束，已退出"); return; }
            if (pwd.trim().equalsIgnoreCase("b")) continue; // 返回身份选择

            AuthResult result = authService.login(user.trim(), pwd.trim(), roleChoice);
            if (!result.isSuccess()) {
                Cli.err("登录失败：身份、用户名或密码错误");
                Cli.pause(in, "按回车重试…");
                continue;
            }

            // 分发菜单前先绑定数据库账号
            DbUtil.setAccount(result.getDbAccount());
            Cli.clear();
            Cli.banner("登录成功", "欢迎 " + result.getRole().getLabel() + " · " + user.trim());
            Cli.ok("身份校验通过，正在进入" + (result.getRole() == Role.ADMIN ? "管理端" : "用户端") + "…");
            Cli.pause(in, "按回车继续…");

            if (result.getRole() == Role.ADMIN) {
                new AdminMenu().run(in);
            } else {
                new UserMenu(result.getRole(), user.trim(), result.getUserId(), result.getStudentNo()).run(in);
            }
            return;
        }
    }
}
