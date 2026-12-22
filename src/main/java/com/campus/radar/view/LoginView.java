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
        int choice = readInt(in, 0);
        System.out.print("  用户名：");
        String user = in.next();
        System.out.print("  密码：");
        String pwd = in.next();

        AuthResult result = authService.login(user, pwd, choice);
        if (!result.isSuccess()) {
            Cli.err("登录失败：身份、用户名或密码错误");
            return;
        }

        // 飞书 10.2：分发菜单前先绑定数据库账号
        DbUtil.setAccount(result.getDbAccount());
        Cli.ok("登录成功，欢迎" + result.getRole().getLabel());

        if (result.getRole() == Role.ADMIN) {
            new AdminMenu().run(in);
        } else {
            new UserMenu(result.getRole()).run(in);
        }
    }

    private int readInt(Scanner in, int def) {
        String s = in.next();
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
