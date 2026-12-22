package com.campus.radar.view;

import com.campus.radar.auth.Role;
import com.campus.radar.dao.ActivityDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.service.ActivityService;
import com.campus.radar.service.ReminderService;
import com.campus.radar.service.ScoreResult;
import com.campus.radar.service.ScoreService;
import com.campus.radar.service.SubscriptionService;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/** 用户端菜单：分层导航，主菜单 → 子页面，每页可返回上一级。 */
public class UserMenu {
    private final Role role;
    private final String username;
    // 登录态：userId 用于订阅/提醒，studentNo 用于档案/流水——均来自认证结果，实现数据隔离。
    private final long userId;
    private final String studentNo;

    private final ActivityDao activityDao = new ActivityDao();
    private final ActivityService activityService = new ActivityService(activityDao);
    private final SubscriptionService subscriptionService = new SubscriptionService();
    private final ScoreService scoreService = new ScoreService();

    public UserMenu(Role role, String username, long userId, String studentNo) {
        this.role = role;
        this.username = username;
        this.userId = userId;
        this.studentNo = studentNo;
    }

    public void run(Scanner in) throws Exception {
        while (true) {
            Cli.clear();
            Cli.banner("用户端 · 控制台", "欢迎 " + username + " · 活动查询 / 订阅 / 达标档案");
            Cli.breadcrumb("用户端");
            Cli.item("1", "活动中心", "查询 / 排序 / 订阅 / 提醒 (U01~U04)");
            Cli.item("2", "我的达标档案", "个人画像与达标判定 (U05)");
            Cli.item("0", "退出登录", "返回登录页");
            Cli.footer("输入编号进入 · b 返回", "当前学生 " + studentNo);

            String c = Cli.cmd(in);
            if (c == null) { Cli.info("输入结束，已退出用户端"); return; }
            switch (c) {
                case "1" -> activityPage(in);
                case "2" -> profilePage(in);
                case "0", "b", "3" -> { Cli.clear(); Cli.ok("已退出用户端"); System.out.println(); return; }
                default -> { Cli.err("无效选择，请输入 0~2"); Cli.pause(in); }
            }
        }
    }

    /** 活动中心子页：U01~U04 */
    private void activityPage(Scanner in) throws SQLException {
        while (true) {
            Cli.clear();
            Cli.banner("活动中心", "发现活动 · 订阅匹配 · 新活动提醒");
            Cli.breadcrumb("用户端", "活动中心");
            Cli.item("1", "全部活动", "按积分排序展示 (U02)");
            Cli.item("2", "订阅匹配", "命中我的订阅关键词 (U03)");
            Cli.item("3", "新活动提醒", "扫描并按规则提醒 (U04)");
            Cli.item("0", "返回上一级", "回到用户端菜单");
            Cli.footer("输入编号；b 返回上一级");

            String c = Cli.cmd(in);
            if (c == null) return;
            switch (c) {
                case "1" -> { pageActivities(in); }
                case "2" -> { showMatches(in); }
                case "3" -> { doRemind(in); }
                case "0", "b", "4" -> { return; }
                default -> { Cli.err("无效选择"); Cli.pause(in); }
            }
        }
    }

    /** 全部活动：按积分排序，分页 */
    private void pageActivities(Scanner in) throws SQLException {
        List<Activity> sorted = activityService.sortByScore(activityDao.listAll());
        final int size = 10;
        int total = Math.max(1, (sorted.size() + size - 1) / size);
        int page = 1;
        while (true) {
            Cli.clear();
            Cli.banner("全部活动 · 按积分排序", "共 " + sorted.size() + " 条 · 第 " + page + "/" + total + " 页");
            Cli.breadcrumb("用户端", "活动中心", "全部活动");
            int from = (page - 1) * size, to = Math.min(from + size, sorted.size());
            String[][] rows = new String[to - from][];
            for (int i = from; i < to; i++) {
                Activity a = sorted.get(i);
                rows[i - from] = new String[]{String.valueOf(a.getId()), a.getTitle(),
                        a.getCategoryName(), a.getEstimatedScore() + "分"};
            }
            Cli.table(new String[]{"ID", "活动标题", "类别", "积分"}, rows);
            Cli.footer("n 下一页 · p 上一页 · b 返回", "第 " + page + "/" + total + " 页 · 显示 " + (from + 1) + "-" + to + " / " + sorted.size());
            String c = Cli.cmd(in);
            if (c == null || c.equals("b") || c.isEmpty()) return;
            if (c.equals("n") && page < total) page++;
            else if (c.equals("p") && page > 1) page--;
            else if (c.equals("n")) Cli.info("已是最后一页");
            else if (c.equals("p")) Cli.info("已是第一页");
        }
    }

    /** 订阅匹配 */
    private void showMatches(Scanner in) throws SQLException {
        List<Activity> hit = subscriptionService.match(userId, activityDao.listAll());
        Cli.clear();
        Cli.banner("订阅匹配", "命中 " + hit.size() + " 条活动");
        Cli.breadcrumb("用户端", "活动中心", "订阅匹配");
        if (hit.isEmpty()) {
            Cli.info("暂无匹配的活动，试试调整订阅关键词");
        } else {
            String[][] rows = new String[hit.size()][];
            for (int i = 0; i < hit.size(); i++) {
                Activity a = hit.get(i);
                rows[i] = new String[]{String.valueOf(a.getId()), a.getTitle(), a.getEstimatedScore() + "分"};
            }
            Cli.table(new String[]{"ID", "活动标题", "积分"}, rows);
        }
        Cli.pause(in);
    }

    /** 新活动提醒 */
    private void doRemind(Scanner in) throws SQLException {
        int n = new ReminderService().scanAndRemind(userId, username, activityDao.listAll());
        Cli.clear();
        Cli.banner("新活动提醒", "扫描完成");
        Cli.breadcrumb("用户端", "活动中心", "新活动提醒");
        Cli.ok("本次提醒 " + n + " 条");
        Cli.pause(in);
    }

    /** 我的达标档案 U05 */
    private void profilePage(Scanner in) throws SQLException {
        while (true) {
            Cli.clear();
            Cli.banner("我的达标档案", "学号 " + studentNo + " · 六类积分与达标判定");
            Cli.breadcrumb("用户端", "我的达标档案");
            Cli.item("1", "查看档案", "六类分明细与达标结论 (U05)");
            Cli.item("0", "返回上一级", "回到用户端菜单");
            Cli.footer("输入编号；b 返回上一级");

            String c = Cli.cmd(in);
            if (c == null) return;
            switch (c) {
                case "1" -> { showProfile(in); }
                case "0", "b", "2" -> { return; }
                default -> { Cli.err("无效选择"); Cli.pause(in); }
            }
        }
    }

    /** 展示真实学生档案：六类分 + 合计 + 达标结论 */
    private void showProfile(Scanner in) throws SQLException {
        ScoreResult r = scoreService.judge(studentNo);
        Cli.clear();
        Cli.banner("个人达标档案", "学号 " + studentNo);
        Cli.breadcrumb("用户端", "我的达标档案", "详情");

        String verdict = r.isJudged() ? (r.isPassed() ? "达标 ✔" : "未达标 ✘") : "仅统计（不判定）";
        Cli.section("达标结论");
        Cli.table(new String[]{"合计积分", "判定状态", "结论"},
                new String[][]{{r.getTotal().toString(), r.isJudged() ? "参与判定" : "不判定", verdict}});

        Cli.section("缺口提示");
        if (r.getGaps().isEmpty()) {
            Cli.ok("无缺口，各类均已达标");
        } else {
            for (String g : r.getGaps()) Cli.line("· " + g);
        }
        Cli.pause(in);
    }
}
