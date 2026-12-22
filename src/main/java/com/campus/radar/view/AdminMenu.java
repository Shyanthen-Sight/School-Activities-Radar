package com.campus.radar.view;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.model.StudentProfile;
import com.campus.radar.service.ActivityService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/** 管理端菜单：分层导航，主菜单 → 子页面，每页可返回上一级。 */
public class AdminMenu {
    private final ActivityDao activityDao = new ActivityDao();
    private final StudentProfileDao profileDao = new StudentProfileDao();
    private final ActivityService activityService = new ActivityService(activityDao);

    public void run(Scanner in) throws Exception {
        while (true) {
            Cli.clear();
            Cli.banner("管理端 · 控制台", "活动管理 / 学生档案 / 计分规则");
            Cli.breadcrumb("管理端");
            Cli.item("1", "活动中心", "查看全部活动 (M01)");
            Cli.item("2", "学生画像", "查询真实学生档案 (M05)");
            Cli.item("3", "积分规则", "六类规则口径说明 (M03)");
            Cli.item("0", "退出登录", "返回登录页");
            Cli.footer("输入编号进入", "管理员 · 系统控制台");

            String c = Cli.cmd(in);
            if (c == null) { Cli.info("输入结束，已退出管理端"); return; }
            switch (c) {
                case "1" -> activityPage(in);
                case "2" -> studentPage(in);
                case "3" -> rulePage(in);
                case "0", "b", "4" -> { Cli.clear(); Cli.ok("已退出管理端"); System.out.println(); return; }
                default -> { Cli.err("无效选择，请输入 0~3"); Cli.pause(in); }
            }
        }
    }

    /** 活动中心子页 */
    private void activityPage(Scanner in) throws SQLException {
        while (true) {
            Cli.clear();
            Cli.banner("活动中心", "活动库一览");
            Cli.breadcrumb("管理端", "活动中心");
            Cli.item("1", "全部活动", "按 id 列出");
            Cli.item("2", "按积分排序", "高积分优先");
            Cli.item("0", "返回上一级", "回到管理端菜单");
            Cli.footer("输入编号选择");

            String c = Cli.cmd(in);
            if (c == null) return;
            switch (c) {
                case "1" -> { pageActivities(activityDao.listAll(), in); }
                case "2" -> { pageActivities(activityService.sortByScore(activityDao.listAll()), in); }
                case "0", "b", "3" -> { return; }
                default -> { Cli.err("无效选择"); Cli.pause(in); }
            }
        }
    }

    /** 学生画像子页：支持输入学号精确查询 */
    private void studentPage(Scanner in) throws SQLException {
        List<StudentProfile> all = profileDao.listAll();
        while (true) {
            Cli.clear();
            Cli.banner("学生画像", "本校真实数据 · 共 " + all.size() + " 人");
            Cli.breadcrumb("管理端", "学生画像");
            Cli.item("1", "查看全部", "分页列出画像");
            Cli.item("2", "按学号查询", "输入 12 位学号");
            Cli.item("0", "返回上一级", "回到管理端菜单");
            Cli.footer("输入编号选择");

            String c = Cli.cmd(in);
            if (c == null) return;
            switch (c) {
                case "1" -> pageStudents(all, in);
                case "2" -> {
                    System.out.print("    学号：");
                    String no = readNo(in);
                    if (no == null || no.equalsIgnoreCase("b")) continue;
                    StudentProfile found = null;
                    for (StudentProfile s : all) if (s.getStudentNo().equals(no)) { found = s; break; }
                    Cli.clear();
                    Cli.banner("学生画像 · 详情");
                    Cli.breadcrumb("管理端", "学生画像", no);
                    if (found == null) {
                        Cli.err("未找到该学号：" + no);
                    } else {
                        Cli.section("基本信息");
                        Cli.keyValue(new String[][]{
                                {"学号", found.getStudentNo()},
                                {"姓名", found.getName()},
                                {"性别", nullToDash(found.getGender())},
                                {"学生类型", nullToDash(found.getStudentType())},
                                {"年级", nullToDash(found.getGrade())},
                                {"专业", nullToDash(found.getMajor())},
                                {"班级", nullToDash(found.getClassName())}
                        });
                        Cli.section("六类得分明细");
                        Cli.keyValue(new String[][]{
                                {"德育", fmt(found.getDeScore())},
                                {"智育", fmt(found.getIntScore())},
                                {"体育", fmt(found.getPeScore())},
                                {"美育", fmt(found.getAeScore())},
                                {"劳育", fmt(found.getLeScore())},
                                {"X模块", fmt(found.getxScore())},
                                {"合计", fmt(totalOf(found))}
                        }, true);
                    }
                    Cli.pause(in);
                }
                case "0", "b", "3" -> { return; }
                default -> { Cli.err("无效选择"); Cli.pause(in); }
            }
        }
    }

    /** 积分规则子页 */
    private void rulePage(Scanner in) {
        Cli.clear();
        Cli.banner("积分规则", "六类口径 · 20 积分 = 1 学分");
        Cli.breadcrumb("管理端", "积分规则");
        Cli.table(new String[]{"类别", "名称", "本科门槛", "计分方式"}, new String[][]{
                {"DE", "德育", "40", "按时长/参与"},
                {"INT", "智育", "20", "竞赛按级别奖项"},
                {"PE", "体育", "20", "按时长"},
                {"AE", "美育", "20", "按参与"},
                {"LE", "劳动教育", "20", "按服务小时"},
                {"X", "X模块", "—", "按参与"}
        });
        Cli.info("达标判定以 score_record(status=1) 汇总为准（飞书二轮纠错口径）");
        Cli.pause(in);
    }

    /** 活动分页表：n/p 翻页，b 返回 */
    private void pageActivities(List<Activity> list, Scanner in) {
        final int size = 10;
        int total = Math.max(1, (list.size() + size - 1) / size);
        int page = 1;
        while (true) {
            Cli.clear();
            Cli.banner("活动中心 · 全部活动", "共 " + list.size() + " 条 · 第 " + page + "/" + total + " 页");
            Cli.breadcrumb("管理端", "活动中心", "全部活动");
            int from = (page - 1) * size, to = Math.min(from + size, list.size());
            String[][] rows = new String[to - from][];
            for (int i = from; i < to; i++) {
                Activity a = list.get(i);
                rows[i - from] = new String[]{String.valueOf(a.getId()), a.getTitle(),
                        a.getCategoryName(), a.getEstimatedScore() + "分", a.getType()};
            }
            Cli.table(new String[]{"ID", "活动标题", "类别", "估值", "类型"}, rows);
            Cli.footer("n 下一页 · p 上一页 · b 返回", "第 " + page + "/" + total + " 页 · 显示 " + (from + 1) + "-" + to + " / " + list.size());
            String c = Cli.cmd(in);
            if (c == null || c.equals("b") || c.isEmpty()) return;
            if (c.equals("n") && page < total) page++;
            else if (c.equals("p") && page > 1) page--;
            else if (c.equals("n")) Cli.info("已是最后一页");
            else if (c.equals("p")) Cli.info("已是第一页");
        }
    }

    /** 学生分页表 */
    private void pageStudents(List<StudentProfile> list, Scanner in) {
        final int size = 8;
        int total = Math.max(1, (list.size() + size - 1) / size);
        int page = 1;
        while (true) {
            Cli.clear();
            Cli.banner("学生画像 · 全部", "共 " + list.size() + " 人 · 第 " + page + "/" + total + " 页");
            Cli.breadcrumb("管理端", "学生画像", "全部");
            int from = (page - 1) * size, to = Math.min(from + size, list.size());
            String[][] rows = new String[to - from][];
            for (int i = from; i < to; i++) {
                StudentProfile s = list.get(i);
                rows[i - from] = new String[]{s.getStudentNo(), s.getName(), s.getStudentType(),
                        fmt(s.getDeScore()), fmt(s.getIntScore()), fmt(s.getPeScore()),
                        fmt(s.getAeScore()), fmt(s.getLeScore()), fmt(s.getxScore()),
                        fmt(totalOf(s))};
            }
            Cli.table(new String[]{"学号", "姓名", "学生类型", "德育", "智育", "体育", "美育", "劳育", "X模块", "合计"}, rows);
            Cli.footer("n 下一页 · p 上一页 · b 返回", "第 " + page + "/" + total + " 页 · 显示 " + (from + 1) + "-" + to + " / " + list.size());
            String c = Cli.cmd(in);
            if (c == null || c.equals("b") || c.isEmpty()) return;
            if (c.equals("n") && page < total) page++;
            else if (c.equals("p") && page > 1) page--;
            else if (c.equals("n")) Cli.info("已是最后一页");
            else if (c.equals("p")) Cli.info("已是第一页");
        }
    }

    private String readNo(Scanner in) {
        String s = Cli.readLine(in);
        return s == null ? null : s.trim();
    }

    /** 分数统一保留一位小数；null 显示 0.0 */
    private static String fmt(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(1, RoundingMode.HALF_UP).toString();
    }

    /** 六类得分合计 */
    private static BigDecimal totalOf(StudentProfile s) {
        BigDecimal z = BigDecimal.ZERO;
        if (s.getDeScore() != null) z = z.add(s.getDeScore());
        if (s.getIntScore() != null) z = z.add(s.getIntScore());
        if (s.getPeScore() != null) z = z.add(s.getPeScore());
        if (s.getAeScore() != null) z = z.add(s.getAeScore());
        if (s.getLeScore() != null) z = z.add(s.getLeScore());
        if (s.getxScore() != null) z = z.add(s.getxScore());
        return z;
    }

    private static String nullToDash(String s) {
        return s == null || s.isEmpty() ? "—" : s;
    }
}
