package com.campus.radar.view;

import com.campus.radar.auth.Role;
import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.model.StudentProfile;
import com.campus.radar.service.ActivityService;
import com.campus.radar.service.ReminderService;
import com.campus.radar.service.ScoreResult;
import com.campus.radar.service.ScoreService;
import com.campus.radar.service.ScoreSummary;
import com.campus.radar.service.SubscriptionService;

import java.math.BigDecimal;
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
    // 当前学生的完整档案摘要（姓名/年级/专业/班级），进入菜单时查询一次
    private String studentBrief = "";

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
        // 进入菜单时查询当前学生画像，拼出摘要（姓名 · 年级 · 专业）
        StudentProfile sp = new StudentProfileDao().findByStudentNo(studentNo);
        if (sp != null) {
            StringBuilder sb = new StringBuilder();
            if (sp.getName() != null && !sp.getName().isEmpty()) sb.append(sp.getName());
            if (sp.getGrade() != null && !sp.getGrade().isEmpty()) sb.append(" · ").append(sp.getGrade());
            if (sp.getMajor() != null && !sp.getMajor().isEmpty()) sb.append(" · ").append(sp.getMajor());
            studentBrief = sb.toString();
        }
        while (true) {
            Cli.clear();
            Cli.banner("用户端 · 控制台", "欢迎 " + (studentBrief.isEmpty() ? username : studentBrief));
            Cli.breadcrumb("用户端");
            Cli.item("1", "活动中心", "查询 / 排序 / 订阅 / 提醒 (U01~U04)");
            Cli.item("2", "我的达标档案", "个人画像与达标判定 (U05)");
            Cli.item("0", "退出登录", "返回登录页");
            Cli.footer("输入编号进入", studentBrief.isEmpty() ? "当前学生 " + studentNo
                    : studentBrief + " · " + studentNo);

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
            Cli.banner("活动中心", "发现活动 · 订阅管理 · 匹配 · 提醒");
            Cli.breadcrumb("用户端", "活动中心");
            Cli.item("1", "全部活动", "按积分排序展示 (U02)");
            Cli.item("2", "我的订阅", "增删关键词，即时生效");
            Cli.item("3", "订阅匹配", "命中我的订阅关键词 (U03)");
            Cli.item("4", "新活动提醒", "扫描并按规则提醒 (U04)");
            Cli.item("0", "返回上一级", "回到用户端菜单");
            Cli.footer("输入编号选择");

            String c = Cli.cmd(in);
            if (c == null) return;
            switch (c) {
                case "1" -> { pageActivities(in); }
                case "2" -> { manageSubscriptions(in); }
                case "3" -> { showMatches(in); }
                case "4" -> { doRemind(in); }
                case "0", "b", "5" -> { return; }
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

    /** 我的订阅：增删关键词，即时生效 */
    private void manageSubscriptions(Scanner in) throws SQLException {
        while (true) {
            List<String> kws = subscriptionService.listKeywords(userId);
            Cli.clear();
            Cli.banner("我的订阅", "当前 " + kws.size() + " 个关键词 · 增删即时生效");
            Cli.breadcrumb("用户端", "活动中心", "我的订阅");
            if (kws.isEmpty()) {
                Cli.info("尚无订阅关键词，按 a 新增一个（如：讲座 / 竞赛 / 志愿）");
            } else {
                String[][] rows = new String[kws.size()][];
                for (int i = 0; i < kws.size(); i++) {
                    rows[i] = new String[]{String.valueOf(i + 1), kws.get(i)};
                }
                Cli.table(new String[]{"编号", "关键词"}, rows);
            }
            Cli.item("a", "新增关键词", "输入词后回车保存");
            Cli.item("d", "删除关键词", "输入 d 再加编号，如 d 1");
            Cli.item("0", "返回上一级", "回到活动中心");
            Cli.footer("a 新增 · d 编号 删除");

            String c = Cli.cmd(in);
            if (c == null) return;
            if (c.equals("0") || c.equals("b")) return;
            if (c.equals("a")) {
                System.out.print("    新关键词：");
                String kw = Cli.readLine(in);
                if (kw == null) return;
                if (subscriptionService.subscribe(userId, kw)) Cli.ok("已订阅：" + kw.trim());
                else Cli.err("订阅失败：关键词为空或已存在");
                Cli.pause(in);
            } else if (c.startsWith("d")) {
                String arg = c.substring(1).trim();
                int idx = -1;
                try { idx = Integer.parseInt(arg) - 1; } catch (NumberFormatException ignored) { }
                if (idx >= 0 && idx < kws.size()) {
                    String removed = kws.get(idx);
                    if (subscriptionService.unsubscribe(userId, removed)) Cli.ok("已删除：" + removed);
                    else Cli.err("删除失败");
                } else {
                    Cli.err("无效编号，请输入 d 加列表中的编号，如 d 1");
                }
                Cli.pause(in);
            } else {
                Cli.err("无效选择");
                Cli.pause(in);
            }
        }
    }

    /** 订阅匹配 */
    private void showMatches(Scanner in) throws SQLException {
        List<Activity> hit = subscriptionService.match(userId, activityDao.listAll());
        ScoreResult mine = scoreService.judge(studentNo);  // 当前学生的达标结果，用于算各类缺额
        Cli.clear();
        Cli.banner("订阅匹配", "命中 " + hit.size() + " 条活动");
        Cli.breadcrumb("用户端", "活动中心", "订阅匹配");
        if (hit.isEmpty()) {
            Cli.info("暂无匹配的活动，试试调整订阅关键词");
        } else {
            String[][] rows = new String[hit.size()][];
            for (int i = 0; i < hit.size(); i++) {
                Activity a = hit.get(i);
                rows[i] = new String[]{String.valueOf(a.getId()), a.getTitle(),
                        a.getCategoryName() + "分", a.getEstimatedScore() + "分", myLack(mine, a.getCategoryCode())};
            }
            Cli.table(new String[]{"ID", "活动标题", "加分类型", "活动积分", "我的缺额"}, rows);
        }
        Cli.pause(in);
    }

    /** 当前学生在某个活动类别上的缺额：达标线 - 已获得；无门槛/研究生不判定显示 — */
    private String myLack(ScoreResult r, String categoryCode) {
        if (r == null || !r.isJudged()) return "—";
        String name = thresholdName(categoryCode);
        if (name == null) return "—";
        BigDecimal need = r.getThresholds().get(name);
        if (need == null) return "—";                       // 如 X模块无达标线
        BigDecimal got = scoreOf(r.getSummary(), categoryCode);
        BigDecimal lack = need.subtract(got);
        return lack.compareTo(BigDecimal.ZERO) > 0
                ? lack.setScale(1, java.math.RoundingMode.HALF_UP) + "分" : "已达标";
    }

    /** 活动类别代码 → 达标门槛使用的中文类别名 */
    private String thresholdName(String code) {
        if (code == null) return null;
        return switch (code.trim().toUpperCase()) {
            case "DE" -> "德育";
            case "INT" -> "智育";
            case "PE" -> "体育";
            case "AE" -> "美育";
            case "LE" -> "劳育";
            case "X" -> "X模块";
            default -> null;
        };
    }

    /** 从六类汇总中按类别代码取实得分 */
    private BigDecimal scoreOf(ScoreSummary s, String code) {
        if (s == null || code == null) return BigDecimal.ZERO;
        return switch (code.trim().toUpperCase()) {
            case "DE" -> s.getDe();
            case "INT" -> s.getInt_();
            case "PE" -> s.getPe();
            case "AE" -> s.getAe();
            case "LE" -> s.getLe();
            case "X" -> s.getX();
            default -> BigDecimal.ZERO;
        };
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
            Cli.footer("输入编号选择");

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

        // 六类积分明细：类别 / 达标线 / 已获得 / 状态
        Cli.section("六类积分明细");
        String[][] detail = sixScoreRows(r);
        Cli.table(new String[]{"类别", "达标线", "已获得", "状态"}, detail);

        // 达标结论
        Cli.section("达标结论");
        String totalNeed = r.isJudged() ? r.getTotalNeed().toString() : "—";
        Cli.table(new String[]{"合计积分", "达标线", "判定状态", "结论"},
                new String[][]{{r.getTotal().toString(), totalNeed,
                        r.isJudged() ? "参与判定" : "不判定", verdict}});

        // 缺口提示（达标线/已获得/还差，一目了然）
        Cli.section("缺口提示");
        if (r.getGapInfos().isEmpty()) {
            Cli.ok(r.isJudged() ? "无缺口，各类均已达标" : "研究生仅统计，不参与达标判定");
        } else {
            String[][] gapRows = new String[r.getGapInfos().size()][];
            for (int i = 0; i < r.getGapInfos().size(); i++) {
                ScoreResult.GapInfo g = r.getGapInfos().get(i);
                gapRows[i] = new String[]{g.getCategory(), g.getNeed().toString(),
                        g.getGot().toString(), g.getLack().toString()};
            }
            Cli.table(new String[]{"类别", "达标线", "已获得", "还差"}, gapRows);
        }
        Cli.pause(in);
    }

    /** 构造六类积分明细行：DE/INT/PE/AE/LE/X，达标线取规则门槛，状态按是否达标 */
    private String[][] sixScoreRows(ScoreResult r) {
        ScoreSummary s = r.getSummary();
        String[][] rows = new String[6][];
        String[] codes = {"DE", "INT", "PE", "AE", "LE", "X"};
        String[] names = {"德育", "智育", "体育", "美育", "劳育", "X模块"};
        for (int i = 0; i < 6; i++) {
            String got = "0";
            if (s != null) {
                switch (codes[i]) {
                    case "DE"  -> got = s.getDe().toString();
                    case "INT" -> got = s.getInt_().toString();
                    case "PE"  -> got = s.getPe().toString();
                    case "AE"  -> got = s.getAe().toString();
                    case "LE"  -> got = s.getLe().toString();
                    case "X"   -> got = s.getX().toString();
                }
            }
            BigDecimal need = r.getThresholds().get(names[i]);
            String needTxt = (need == null) ? "—" : need.toString();
            String status;
            if (!r.isJudged() || need == null) status = "—";
            else status = new BigDecimal(got).compareTo(need) >= 0 ? "达标 ✓" : "未达标 ✘";
            rows[i] = new String[]{names[i], needTxt, got, status};
        }
        return rows;
    }
}
