package com.campus.radar.view;

import com.campus.radar.auth.Role;
import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.SubscriptionDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.service.ActivityService;
import com.campus.radar.service.ReminderService;
import com.campus.radar.service.ScoreService;
import com.campus.radar.service.ScoreResult;
import com.campus.radar.service.SubscriptionService;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/** 用户端菜单（U01~U06：活动查询、积分排序、订阅匹配、提醒、个人档案） */
public class UserMenu {
    private final Role role;
    private final ActivityDao activityDao = new ActivityDao();
    private final ActivityService activityService = new ActivityService();
    private final SubscriptionService subscriptionService = new SubscriptionService();
    private final ScoreService scoreService = new ScoreService();

    public UserMenu(Role role) { this.role = role; }

    public void run(Scanner in) throws Exception {
        // 样例用户 id=2（student）；演示用，实际应从登录会话取
        long userId = 2;
        boolean loop = true;
        while (loop) {
            Cli.title("用户端菜单");
            Cli.line("1. 查询全部活动 (U01)");
            Cli.line("2. 按积分排序 (U02)");
            Cli.line("3. 订阅匹配活动 (U03)");
            Cli.line("4. 新活动提醒 (U04)");
            Cli.line("5. 个人达标档案 (U05)");
            Cli.line("0. 退出登录");
            System.out.print("  请选择：");
            int c = readInt(in, -1);
            switch (c) {
                case 1 -> queryActivities();
                case 2 -> sortActivities();
                case 3 -> matchSubscriptions(userId);
                case 4 -> remind(userId);
                case 5 -> profile();
                case 0 -> loop = false;
                default -> Cli.err("无效选择");
            }
        }
    }

    private void queryActivities() throws SQLException {
        for (Activity a : activityDao.listAll()) Cli.line(a.getTitle() + "  " + a.calcScore() + "分");
    }

    private void sortActivities() throws SQLException {
        List<Activity> sorted = activityService.sortByScore(activityDao.listAll());
        for (Activity a : sorted) Cli.line(a.getTitle() + "  " + a.calcScore() + "分");
    }

    private void matchSubscriptions(long userId) throws SQLException {
        List<Activity> hit = subscriptionService.match(userId, activityDao.listAll());
        for (Activity a : hit) Cli.line("命中：" + a.getTitle());
        Cli.ok("命中 " + hit.size() + " 条");
    }

    private void remind(long userId) throws SQLException {
        int n = new ReminderService().scanAndRemind(userId, "同学", activityDao.listAll());
        Cli.ok("本次提醒 " + n + " 条");
    }

    private void profile() throws SQLException {
        ScoreResult r = scoreService.judge("202600010001");
        System.out.println("  合计：" + r.getTotal() + "，达标：" + (r.isJudged() ? r.isPassed() : "仅统计"));
        for (String g : r.getGaps()) Cli.line(g);
    }

    private int readInt(Scanner in, int def) {
        String s = in.next();
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
