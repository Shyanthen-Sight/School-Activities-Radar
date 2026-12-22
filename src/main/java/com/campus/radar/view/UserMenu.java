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
    private final String username;
    private final ActivityDao activityDao = new ActivityDao();
    private final ActivityService activityService = new ActivityService();
    private final SubscriptionService subscriptionService = new SubscriptionService();
    private final ScoreService scoreService = new ScoreService();

    public UserMenu(Role role, String username) {
        this.role = role;
        this.username = username;
    }

    public void run(Scanner in) throws Exception {
        // 演示用户 user_id=2（student）；档案绑定本校真实学生 232154101137（夏飞，本科，合计200 达标临界）。
        // 注：user 表未存学号关联字段，真实项目应在 user 表加 student_no 后从会话取。
        long userId = 2;
        String studentNo = "232154101137";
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
            int c = Cli.readInt(in, -1);
            if (c == -1) { Cli.err("输入结束，已退出"); break; }
            switch (c) {
                case 1 -> queryActivities();
                case 2 -> sortActivities();
                case 3 -> matchSubscriptions(userId);
                case 4 -> remind(userId);
                case 5 -> profile(studentNo);
                case 0 -> { Cli.ok("已退出用户端"); loop = false; }
                default -> Cli.err("无效选择，请输入 0~5");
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
        int n = new ReminderService().scanAndRemind(userId, username, activityDao.listAll());
        Cli.ok("本次提醒 " + n + " 条");
    }

    private void profile(String studentNo) throws SQLException {
        ScoreResult r = scoreService.judge(studentNo);
        System.out.println("  合计：" + r.getTotal() + "，达标：" + (r.isJudged() ? r.isPassed() : "仅统计"));
        for (String g : r.getGaps()) Cli.line(g);
    }
}
