package com.campus.radar.view;

import com.campus.radar.auth.AuthResult;
import com.campus.radar.auth.Role;
import com.campus.radar.service.AuthService;
import com.campus.radar.util.DbUtil;

import java.util.Scanner;

/** 统一登录入口（飞书 10.2：选 1 管理员 / 2 用户，判别后绑定数据库账号再分发菜单） */
public class LoginView {
    private final AuthService authService = new AuthService();

    public void run(Scanner in) throws Exception {
        Cli.title("校园活动雷达 · 登录");
        System.out.println("  1) 管理员登录    2) 用户登录");
        System.out.print("  请选择身份 (1/2)：");
        int choice = Cli.readInt(in, 0);
        if (choice != 1 && choice != 2) {
            Cli.err("身份只能选 1 或 2");
            return;
        }
        System.out.print("  用户名：");
        String user = Cli.readLine(in);
        if (user == null) { Cli.err("输入结束，已退出"); return; }
        System.out.print("  密码：");
        String pwd = Cli.readLine(in);
        if (pwd == null) { Cli.err("输入结束，已退出"); return; }

        AuthResult result = authService.login(user.trim(), pwd.trim(), choice);
        if (!result.isSuccess()) {
            Cli.err("登录失败：身份、用户名或密码错误");
            return;
        }

        // 飞书 10.2：分发菜单前先绑定数据库账号
        DbUtil.setAccount(result.getDbAccount());
        Cli.ok("登录成功，欢迎" + result.getRole().getLabel() + " " + user.trim());

        if (result.getRole() == Role.ADMIN) {
            new AdminMenu().run(in);
        } else {
            new UserMenu(result.getRole(), user.trim()).run(in);
        }
    }
}
