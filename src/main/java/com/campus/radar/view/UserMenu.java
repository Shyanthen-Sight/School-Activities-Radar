package com.campus.radar.view;

import com.campus.radar.auth.Role;
import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.ReminderRuleDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.util.DbUtil;
import com.campus.radar.entity.Activity;
import com.campus.radar.model.StudentProfile;
import com.campus.radar.service.ActivityService;
import com.campus.radar.service.ReminderService;
import com.campus.radar.service.ScoreResult;
import com.campus.radar.service.ScoreService;
import com.campus.radar.service.ScoreSummary;
import com.campus.radar.service.StudentStatsService;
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
    private final String dbAccount;
    // 当前学生的完整档案摘要（姓名/年级/专业/班级），进入菜单时查询一次
    private String studentBrief = "";
    private StudentProfile myProfile;

    private final ActivityDao activityDao = new ActivityDao();
    private final ActivityService activityService = new ActivityService(activityDao);
    private final SubscriptionService subscriptionService = new SubscriptionService();
    private final ScoreService scoreService = new ScoreService();

    public UserMenu(Role role, String username, long userId, String studentNo, String dbAccount) {
        this.role = role;
        this.username = username;
        this.userId = userId;
        this.studentNo = studentNo;
        this.dbAccount = dbAccount;
    }

    public void run(Scanner in) throws Exception {
        // 进入菜单时查询当前学生画像，拼出摘要（姓名 · 年级 · 专业）
        myProfile = new StudentProfileDao().findByStudentNo(studentNo);
        if (myProfile != null) {
            StringBuilder sb = new StringBuilder();
            if (myProfile.getName() != null && !myProfile.getName().isEmpty()) sb.append(myProfile.getName());
            if (myProfile.getGrade() != null && !myProfile.getGrade().isEmpty()) sb.append(" · ").append(myProfile.getGrade());
            if (myProfile.getMajor() != null && !myProfile.getMajor().isEmpty()) sb.append(" · ").append(myProfile.getMajor());
            studentBrief = sb.toString();
        }
        while (true) {
            Cli.clear();
            Cli.banner("控制台");
            Cli.breadcrumb("用户端");
            Cli.item("1", "全部活动", "按积分排序展示");
            Cli.item("2", "报名参与活动", "报名后生成待审核积分流水");
            Cli.item("3", "我的订阅", "增删关键词，即时生效");
            Cli.item("4", "订阅匹配", "命中我的订阅关键词");
            Cli.item("5", "新活动提醒", "扫描并按规则提醒");
            Cli.item("6", "提醒规则设置", "类别/最低分/关键词自助增删");
            Cli.item("7", "我的达标档案", "六类分明细与达标判定");
            Cli.item("8", "我的数据图表", "我的分 vs 同身份平均分");
            Cli.item("0", "退出登录", "返回登录页");
            Cli.footer("输入编号选择", studentBrief.isEmpty() ? "当前学生 " + studentNo
                    : studentBrief + " · " + studentNo);

            String c = Cli.promptCmd(in, "请选择功能（0~8）");
            if (c == null) { Cli.info("输入结束，已退出用户端"); return; }
            switch (c) {
                case "1" -> { pageActivities(in); }
                case "2" -> { joinActivity(in); }
                case "3" -> { manageSubscriptions(in); }
                case "4" -> { showMatches(in); }
                case "5" -> { doRemind(in); }
                case "6" -> { manageReminderRules(in); }
                case "7" -> { showProfile(in); }
                case "8" -> { showMyCharts(in); }
                case "0", "b" -> { Cli.clear(); Cli.ok("已退出用户端"); System.out.println(); return; }
                default -> { Cli.err("无效选择，请输入 0~8"); Cli.pause(in); }
            }
        }
    }

    /** 全部活动：按积分排序，分页 */
    private void pageActivities(Scanner in) throws SQLException {
        List<Activity> sorted = activityService.sortByScore(activityDao.listPublished());
        final int size = 10;
        int total = Math.max(1, (sorted.size() + size - 1) / size);
        int page = 1;
        while (true) {
            Cli.clear();
            Cli.banner("全部活动 · 按积分排序", "共 " + sorted.size() + " 条 · 第 " + page + "/" + total + " 页");
            Cli.breadcrumb("用户端", "全部活动");
            int from = (page - 1) * size, to = Math.min(from + size, sorted.size());
            String[][] rows = new String[to - from][];
            for (int i = from; i < to; i++) {
                Activity a = sorted.get(i);
                rows[i - from] = new String[]{String.valueOf(a.getId()), a.getTitle(),
                        a.getCategoryName(), a.getEstimatedScore() + "分"};
            }
            Cli.table(new String[]{"ID", "活动标题", "类别", "积分"}, rows);
            Cli.footer("n 下一页 · p 上一页 · b 返回", "第 " + page + "/" + total + " 页 · 显示 " + (from + 1) + "-" + to + " / " + sorted.size());
            String c = Cli.promptCmd(in, "翻页 / 返回（n/p/b）");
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
            Cli.breadcrumb("用户端", "我的订阅");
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
            Cli.item("d", "删除关键词", "删除一个订阅关键词");
            Cli.item("0", "返回上一级", "回到用户端菜单");
            Cli.footer("a 新增 · d 删除 · 0 返回");

            String c = Cli.promptCmd(in, "操作（a新增/d删除/0返回）");
            if (c == null) return;
            if (c.equals("0") || c.equals("b")) return;
            if (c.equals("a")) {
                String kw = Cli.input(in, "新关键词");
                if (kw == null) return;
                if (subscriptionService.subscribe(userId, kw)) Cli.ok("已订阅：" + kw.trim());
                else Cli.err("订阅失败：关键词为空或已存在");
                Cli.pause(in);
            } else if (c.equals("d")) {
                String arg = Cli.input(in, "订阅编号");
                if (arg == null) return;
                int idx = -1;
                try { idx = Integer.parseInt(arg.trim()) - 1; } catch (NumberFormatException ignored) { }
                if (idx >= 0 && idx < kws.size()) {
                    String removed = kws.get(idx);
                    if (subscriptionService.unsubscribe(userId, removed)) Cli.ok("已删除：" + removed);
                    else Cli.err("删除失败");
                } else {
                    Cli.err("无效编号，请输入列表中的编号");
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
        List<Activity> hit = subscriptionService.match(userId, activityDao.listPublished());
        ScoreResult mine = scoreService.judge(studentNo);  // 当前学生的达标结果，用于算各类缺额
        Cli.clear();
        Cli.banner("订阅匹配", "命中 " + hit.size() + " 条活动");
        Cli.breadcrumb("用户端", "订阅匹配");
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
        int n = new ReminderService().scanAndRemind(userId, username, activityDao.listPublished());
        Cli.clear();
        Cli.banner("新活动提醒", "扫描完成");
        Cli.breadcrumb("用户端", "新活动提醒");
        Cli.ok("本次提醒 " + n + " 条");
        Cli.pause(in);
    }

    /** F06 报名参与活动：选活动 → 生成待审核流水（status=0），进入管理员 M04 审核队列 */
    private void joinActivity(Scanner in) throws SQLException {
        List<Activity> list = activityDao.listPublished();
        Cli.clear();
        Cli.banner("报名参与活动", "共 " + list.size() + " 条已发布活动 · 报名后生成待审核流水");
        Cli.breadcrumb("用户端", "报名参与活动");
        if (list.isEmpty()) { Cli.info("暂无可报名活动"); Cli.pause(in); return; }
        String[][] rows = new String[list.size()][];
        for (int i = 0; i < list.size(); i++) {
            Activity a = list.get(i);
            rows[i] = new String[]{String.valueOf(a.getId()), a.getTitle(),
                    a.getCategoryName(), a.getEstimatedScore() + "分", a.getTypeName()};
        }
        Cli.table(new String[]{"编号", "活动标题", "类别", "估值", "类型"}, rows);

        String raw = Cli.input(in, "活动编号（b 返回）");
        if (raw == null) return;
        raw = raw.trim();
        if (raw.equalsIgnoreCase("b") || raw.isEmpty()) return;
        long aid;
        try { aid = Long.parseLong(raw); }
        catch (NumberFormatException e) { Cli.err("编号必须是数字"); Cli.pause(in); return; }
        Activity target = null;
        for (Activity a : list) if (a.getId() == aid) { target = a; break; }
        if (target == null) { Cli.err("未找到编号 " + aid + " 的活动"); Cli.pause(in); return; }

        String scoreTxt = Cli.input(in, "本次可获积分（如 " + target.getEstimatedScore() + "）");
        if (scoreTxt == null) return;
        BigDecimal score;
        try { score = new BigDecimal(scoreTxt.trim()); }
        catch (NumberFormatException e) { Cli.err("积分必须是数字"); Cli.pause(in); return; }
        if (score.compareTo(BigDecimal.ZERO) <= 0) { Cli.err("积分必须大于 0"); Cli.pause(in); return; }
        String reason = Cli.input(in, "得分事由（如：全程参加）");
        if (reason == null) return;

        long rid = scoreService.apply(aid, studentNo, target.getCategoryCode(), score, reason.trim());
        DbUtil.setAccount(dbAccount);   // 恢复学生账号，避免权限串用
        Cli.clear();
        Cli.banner("报名成功");
        Cli.breadcrumb("用户端", "报名参与活动", "结果");
        Cli.keyValue(new String[][]{
                {"活动", target.getTitle()},
                {"类别", target.getCategoryName()},
                {"积分", score.stripTrailingZeros().toPlainString() + "分"},
                {"流水编号", String.valueOf(rid)},
                {"当前状态", "待管理员审核"}
        }, true);
        Cli.info("审核通过后才会计入你的达标积分");
        Cli.pause(in);
    }

    /** U04 提醒规则自助配置：类别 + 最低分值 + 关键词三层过滤，支持增删启停 */
    private void manageReminderRules(Scanner in) throws SQLException {
        ReminderRuleDao dao = new ReminderRuleDao();
        String[] catCodes = {"DE", "INT", "PE", "AE", "LE", "X"};
        String[] catNames = {"德育", "智育", "体育", "美育", "劳育", "X模块"};
        while (true) {
            List<ReminderRuleDao.Rule> rules = dao.listAll(userId);
            Cli.clear();
            Cli.banner("提醒规则设置", "共 " + rules.size() + " 条 · 类别/最低分/关键词三层过滤");
            Cli.breadcrumb("用户端", "提醒规则设置");
            if (rules.isEmpty()) {
                Cli.info("尚无提醒规则，按 a 新增一条");
            } else {
                String[][] rows = new String[rules.size()][];
                for (int i = 0; i < rules.size(); i++) {
                    ReminderRuleDao.Rule r = rules.get(i);
                    String cat = "全部";
                    for (int j = 0; j < catCodes.length; j++)
                        if (catCodes[j].equals(r.categoryCode)) cat = catNames[j];
                    rows[i] = new String[]{String.valueOf(i + 1), String.valueOf(r.id), cat,
                            r.minScore == null ? "不限" : r.minScore.stripTrailingZeros().toPlainString() + "分",
                            r.keyword == null || r.keyword.isEmpty() ? "不限" : r.keyword,
                            r.enabled ? "启用" : "停用"};
                }
                Cli.table(new String[]{"编号", "规则号", "类别", "最低分", "关键词", "状态"}, rows);
            }
            Cli.item("a", "新增规则", "按引导录入类别/最低分/关键词");
            Cli.item("d", "删除规则", "删除一条提醒规则");
            Cli.item("t", "启停规则", "启用或停用一条规则");
            Cli.item("0", "返回上一级", "回到用户端菜单");
            String c = Cli.promptCmd(in, "操作（a新增/d删除/t启停/0返回）");
            if (c == null || c.equals("0") || c.equals("b")) return;
            if (c.equals("a")) {
                String catChoice = Cli.promptCmd(in, "关注类别（0全部/1德育/2智育/3体育/4美育/5劳育/6拓展）");
                if (catChoice == null) return;
                int ci;
                try { ci = Integer.parseInt(catChoice); } catch (NumberFormatException e) { ci = -1; }
                if (ci < 0 || ci > 6) { Cli.err("无效类别"); Cli.pause(in); continue; }
                String cat = ci == 0 ? null : catCodes[ci - 1];
                String minTxt = Cli.input(in, "最低分值（直接回车不限）");
                if (minTxt == null) return;
                BigDecimal min = null;
                if (!minTxt.trim().isEmpty()) {
                    try { min = new BigDecimal(minTxt.trim()); }
                    catch (NumberFormatException e) { Cli.err("分值必须是数字"); Cli.pause(in); continue; }
                }
                String kw = Cli.input(in, "附加关键词（直接回车不限）");
                if (kw == null) return;
                dao.add(userId, cat, min, kw.trim().isEmpty() ? null : kw.trim());
                Cli.ok("已新增提醒规则");
                Cli.pause(in);
            } else if (c.equals("d") || c.equals("t")) {
                String arg = Cli.input(in, "规则编号");
                if (arg == null) return;
                int idx = -1;
                try { idx = Integer.parseInt(arg.trim()) - 1; } catch (NumberFormatException ignored) { }
                if (idx < 0 || idx >= rules.size()) {
                    Cli.err("无效编号，请输入列表中的编号");
                } else {
                    ReminderRuleDao.Rule r = rules.get(idx);
                    int n = c.equals("d") ? dao.delete(userId, r.id) : dao.toggle(userId, r.id);
                    if (n > 0) Cli.ok(c.equals("d") ? "已删除规则 " + r.id : "已切换规则 " + r.id + " 状态");
                    else Cli.err("操作失败");
                }
                Cli.pause(in);
            } else {
                Cli.err("无效选择");
                Cli.pause(in);
            }
        }
    }

    /** 我的数据图表：个人画像六类分 / 合计分 vs 同身份平均分（画像快照口径） */
    private void showMyCharts(Scanner in) throws SQLException {
        StudentProfile me = myProfile != null ? myProfile
                : new StudentProfileDao().findByStudentNo(studentNo);
        if (me == null) {
            Cli.clear();
            Cli.banner("我的数据图表");
            Cli.breadcrumb("用户端", "我的数据图表");
            Cli.err("未找到当前学号对应的学生画像");
            Cli.pause(in);
            return;
        }

        String type = (me.getStudentType() == null || me.getStudentType().isEmpty())
                ? "未分组" : me.getStudentType();
        boolean hasGrade = me.getGrade() != null && !me.getGrade().isEmpty();
        String grade = hasGrade ? me.getGrade() : "未分级";
        List<StudentProfile> all = new StudentProfileDao().listAll();
        StudentStatsService.Averages avg = hasGrade
                ? StudentStatsService.averageByGrade(all, me.getStudentType(), me.getGrade())
                : StudentStatsService.averageByType(all, me.getStudentType());
        String groupLabel = hasGrade ? "同年级" : "同身份";
        double[] mine = StudentStatsService.sixOf(me);
        double[] average = avg.getSix();

        String[] names = {"德育", "智育", "体育", "美育", "劳育", "X模块"};
        String[] mineText = new String[6];
        String[] avgText = new String[6];
        double max = 0;
        for (int i = 0; i < 6; i++) {
            mineText[i] = String.format("%.2f", mine[i]);
            avgText[i] = String.format("%.2f", average[i]);
            max = Math.max(max, Math.max(mine[i], average[i]));
        }

        Cli.clear();
        Cli.banner("我的数据图表", "学号 " + studentNo + " · " + type
                + " · " + grade + " · " + groupLabel + " " + avg.getCount() + " 人");
        Cli.breadcrumb("用户端", "我的数据图表");

        Cli.section("一、六类积分：我的分 vs " + groupLabel + "平均");
        Cli.compareChart(names, mine, average, mineText, avgText, max, 32);
        System.out.println();
        Cli.compareNote("图例", "█ 我的分  ▒ " + groupLabel + "平均  ░ 距满格剩余");
        Cli.compareNote("口径", hasGrade ? "画像快照；只统计同年级同身份学生"
                : "画像快照；未填年级，按同身份统计");

        Cli.section("二、合计积分对比");
        double myTotal = StudentStatsService.totalOf(me);
        double avgTotal = avg.getTotal();
        Cli.compareChart(new String[]{"合计"}, new double[]{myTotal}, new double[]{avgTotal},
                new String[]{String.format("%.2f", myTotal)},
                new String[]{String.format("%.2f", avgTotal)},
                Math.max(myTotal, avgTotal), 32);
        System.out.println();
        Cli.compareNote("图例", "█ 我的合计  ▒ " + groupLabel + "均分  ░ 剩余");
        Cli.compareNote("提示", "达标档案按流水统计，口径不同");
        if ("研究生".equals(type)) Cli.compareNote("说明", "研究生只统计不判定");

        Cli.pause(in, "按回车返回用户端菜单…");
    }

    /** 展示真实学生档案：六类分 + 合计 + 达标结论 */
    private void showProfile(Scanner in) throws SQLException {
        ScoreResult r = scoreService.judge(studentNo);
        Cli.clear();
        Cli.banner("个人达标档案", "学号 " + studentNo);
        Cli.breadcrumb("用户端", "我的达标档案");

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
