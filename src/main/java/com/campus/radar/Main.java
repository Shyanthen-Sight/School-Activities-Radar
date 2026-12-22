package com.campus.radar;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.model.StudentProfile;
import com.campus.radar.util.DbUtil;
import com.campus.radar.view.Cli;
import com.campus.radar.view.LoginView;

import java.util.List;
import java.util.Scanner;

/**
 * 校园活动雷达 · 启动入口。
 * 默认进入双端 CLI 登录；带参数 demo 走无交互演示（便于打包验证与答辩展示）。
 */
public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && "demo".equalsIgnoreCase(args[0])) {
            demo();
        } else {
            DbUtil.setAccount("radar_reader");
            new LoginView().run(new Scanner(System.in));
        }
        DbUtil.close();
    }

    /** 无交互演示：连库查询 + 多态计分 + F01 采集链 */
    private static void demo() throws Exception {
        Cli.title("校园活动雷达 · 演示模式");
        StudentProfileDao dao = new StudentProfileDao();
        Cli.ok("学生数：" + dao.countAll());
        for (StudentProfile s : dao.listAll()) {
            System.out.println("  " + s.getStudentNo() + "  " + s.getName()
                    + "  " + s.getStudentType() + "  德育" + s.getDeScore());
        }
        List<Activity> activities = new ActivityDao().listAll();
        for (Activity a : activities) {
            System.out.println("  " + a.getId() + "  " + a.summary() + "  [来源:" + a.getSource() + "]");
        }
        Cli.ok("共采集 " + activities.size() + " 条活动");
    }
}
