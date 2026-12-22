package com.campus.radar.view;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.model.StudentProfile;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/** 管理端菜单（M01~M08 的 CLI 呈现：活动管理、学生档案、采集、审核等） */
public class AdminMenu {
    private final ActivityDao activityDao = new ActivityDao();
    private final StudentProfileDao profileDao = new StudentProfileDao();

    public void run(Scanner in) throws Exception {
        boolean loop = true;
        while (loop) {
            Cli.title("管理端菜单");
            Cli.line("1. 查看全部活动 (M01)");
            Cli.line("2. 查看学生画像 (M05)");
            Cli.line("3. 积分规则说明 (M03)");
            Cli.line("0. 退出登录");
            System.out.print("  请选择：");
            int c = readInt(in, -1);
            switch (c) {
                case 1 -> listActivities();
                case 2 -> listStudents();
                case 3 -> Cli.info("积分规则见 schema.sql 的 score_rule 表");
                case 0 -> loop = false;
                default -> Cli.err("无效选择");
            }
        }
    }

    private void listActivities() throws SQLException {
        List<Activity> list = activityDao.listAll();
        for (Activity a : list) Cli.line(a.getId() + "  " + a.getTitle() + "  " + a.calcScore() + "分");
        Cli.ok("共 " + list.size() + " 条活动");
    }

    private void listStudents() throws SQLException {
        for (StudentProfile s : profileDao.listAll()) {
            Cli.line(s.getStudentNo() + "  " + s.getName() + "  " + s.getStudentType());
        }
    }

    private int readInt(Scanner in, int def) {
        String s = in.next();
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
