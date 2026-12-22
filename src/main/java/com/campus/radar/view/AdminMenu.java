package com.campus.radar.view;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.AuditLogDao;
import com.campus.radar.dao.ReminderRuleDao;
import com.campus.radar.dao.ScoreRecordDao;
import com.campus.radar.dao.ScoreRuleDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.dao.SubscriptionDao;
import com.campus.radar.dao.UserDao;
import com.campus.radar.entity.User;
import com.campus.radar.fetch.Fetcher;
import com.campus.radar.fetch.MockFetcher;
import com.campus.radar.fetch.WebFetcher;
import com.campus.radar.fetch.WiseduFetcher;
import com.campus.radar.util.DbUtil;
import com.campus.radar.entity.Activity;
import com.campus.radar.entity.ActivityFactory;
import com.campus.radar.entity.Competition;
import com.campus.radar.entity.Lecture;
import com.campus.radar.entity.Volunteer;
import com.campus.radar.model.StudentProfile;
import com.campus.radar.service.ActivityService;
import com.campus.radar.service.ScoreResult;
import com.campus.radar.service.ScoreRuleFactory;
import com.campus.radar.service.ScoreService;
import com.campus.radar.service.ScoreSummary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/** 管理端菜单：分层导航，主菜单 → 子页面，每页可返回上一级。 */
public class AdminMenu {
    private final ActivityDao activityDao = new ActivityDao();
    private final StudentProfileDao profileDao = new StudentProfileDao();
    private final ActivityService activityService = new ActivityService(activityDao);

    public void run(Scanner in) throws Exception {
        List<StudentProfile> all = profileDao.listAll(); // 画像列表与学号查询共用，只查一次
        while (true) {
            Cli.clear();
            Cli.banner("管理端 · 控制台", "活动管理 / 学生档案 / 积分统计 / 用户与数据");
            Cli.breadcrumb("管理端");
            Cli.item("1", "全部活动", "按编号列出");
            Cli.item("2", "按积分排序", "高积分优先");
            Cli.item("3", "发布活动", "录入并发布新活动");
            Cli.item("4", "删除活动", "下架或彻底删除");
            Cli.item("5", "学生画像", "分页列出全部真实学生");
            Cli.item("6", "按学号查询", "输入 12 位学号查档案");
            Cli.item("7", "积分规则", "六类规则口径说明");
            Cli.item("8", "积分审核", "待审核流水通过/驳回，写审核记录");
            Cli.item("9", "分类统计", "六类积分分布与达标率");
            Cli.item("10", "图表统计", "字符条形图：六类均分/分数段/达标率");
            Cli.item("11", "订阅管理", "跨用户查看与删除订阅关键词");
            Cli.item("12", "用户管理", "查询用户、启停与角色调整");
            Cli.item("13", "数据源切换", "并发采集+去重入库");
            Cli.item("0", "退出登录", "返回登录页");
            Cli.footer("输入编号选择", "管理员 · 系统控制台");

            String c = Cli.promptCmd(in, "请选择功能（0~13）");
            if (c == null) { Cli.info("输入结束，已退出管理端"); return; }
            switch (c) {
                case "1" -> pageActivities(activityDao.listAll(), in);
                case "2" -> pageActivities(activityService.sortByScore(activityDao.listAll()), in);
                case "3" -> publishActivity(in);
                case "4" -> deleteActivity(in);
                case "5" -> pageStudents(all, in);
                case "6" -> queryStudent(all, in);
                case "7" -> rulePage(in);
                case "8" -> auditPage(in);
                case "9" -> categoryStatsPage(in);
                case "10" -> chartStatsPage(all, in);
                case "11" -> subscriptionAdminPage(in);
                case "12" -> userManagePage(in);
                case "13" -> dataSourcePage(in);
                case "0", "b" -> { Cli.clear(); Cli.ok("已退出管理端"); System.out.println(); return; }
                default -> { Cli.err("无效选择，请输入 0~13"); Cli.pause(in); }
            }
        }
    }

    /** 按学号精确查询学生档案（主菜单直达） */
    private void queryStudent(List<StudentProfile> all, Scanner in) throws SQLException {
        Cli.clear();
        Cli.banner("按学号查询", "输入 12 位学号精确查询学生档案");
        Cli.breadcrumb("管理端", "按学号查询");
        String no = Cli.input(in, "学号");
        if (no != null) no = no.trim();
        if (no == null || no.equalsIgnoreCase("b")) return;
        StudentProfile found = null;
        for (StudentProfile s : all) if (s.getStudentNo().equals(no)) { found = s; break; }
        Cli.clear();
        Cli.banner("学生画像 · 详情");
        Cli.breadcrumb("管理端", "学生画像 · 详情");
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
            showGapSection(found);
        }
        Cli.pause(in);
    }

    /** 达标差额：六大类 + 合计的达标线/已获得/差额，并给出总差额分数 */
    private void showGapSection(StudentProfile s) {
        ScoreSummary sum = new ScoreSummary();
        sum.setDe(nvl(s.getDeScore()));
        sum.setInt_(nvl(s.getIntScore()));
        sum.setPe(nvl(s.getPeScore()));
        sum.setAe(nvl(s.getAeScore()));
        sum.setLe(nvl(s.getLeScore()));
        sum.setX(nvl(s.getxScore()));
        ScoreResult r = ScoreRuleFactory.of(s.getStudentType()).judge(sum);

        String[] names = {"德育", "智育", "体育", "美育", "劳育", "X模块"};
        BigDecimal[] got = {sum.getDe(), sum.getInt_(), sum.getPe(), sum.getAe(), sum.getLe(), sum.getX()};
        String[][] rows = new String[7][];
        BigDecimal categoryLack = BigDecimal.ZERO;

        for (int i = 0; i < names.length; i++) {
            BigDecimal need = r.getThresholds().get(names[i]);
            String needTxt = need == null ? "—" : fmt(need);
            String gapTxt;
            if (!r.isJudged()) gapTxt = "不判定";
            else if (need == null) gapTxt = "—";
            else {
                BigDecimal lack = need.subtract(got[i]).max(BigDecimal.ZERO);
                categoryLack = categoryLack.add(lack);
                gapTxt = lack.compareTo(BigDecimal.ZERO) > 0 ? fmt(lack) + "分" : "已达标";
            }
            rows[i] = new String[]{names[i], needTxt, fmt(got[i]), gapTxt};
        }
        BigDecimal totalLack = r.isJudged()
                ? r.getTotalNeed().subtract(sum.total()).max(BigDecimal.ZERO) : BigDecimal.ZERO;
        String totalGapTxt = !r.isJudged() ? "不判定"
                : totalLack.compareTo(BigDecimal.ZERO) > 0 ? fmt(totalLack) + "分" : "已达标";
        rows[6] = new String[]{"合计", r.isJudged() ? fmt(r.getTotalNeed()) : "—", fmt(sum.total()), totalGapTxt};

        Cli.section("达标差额（还差多少分达标）");
        Cli.table(new String[]{"板块", "达标线", "已获得", "差额"}, rows);

        BigDecimal overall = categoryLack.max(totalLack);
        Cli.keyValue(new String[][]{
                {"分类缺口小计", r.isJudged() ? fmt(categoryLack) + "分" : "—"},
                {"合计缺口", r.isJudged() ? fmt(totalLack) + "分" : "—"},
                {"总差额", r.isJudged() ? fmt(overall) + "分" : "不判定"}
        }, true);
    }

    private static BigDecimal nvl(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    /** M01 发布活动：录入活动信息，按类型多态算分后写入并发布 */
    private void publishActivity(Scanner in) throws SQLException {
        Cli.clear();
        Cli.banner("发布活动", "录入信息后按类型自动算分并发布");
        Cli.breadcrumb("管理端", "发布活动");

        String typeChoice = Cli.promptCmd(in, "活动类型（1讲座/2竞赛/3志愿服务/4自定义）");
        if (typeChoice == null) return;
        String type;
        if (typeChoice.equals("4")) {
            String custom = Cli.input(in, "自定义类型名称");
            if (custom == null) return;
            type = custom.trim();
            if (type.isEmpty()) { Cli.err("类型名称不能为空"); Cli.pause(in); return; }
        } else {
            type = switch (typeChoice) {
                case "1" -> "Lecture";
                case "2" -> "Competition";
                case "3" -> "Volunteer";
                default -> null;
            };
            if (type == null) { Cli.err("无效类型"); Cli.pause(in); return; }
        }

        Activity a = ActivityFactory.create(type);
        a.setType(type);
        a.setSource("admin");
        a.setStatus(1);

        String title = Cli.input(in, "活动标题");
        if (title == null) return;
        title = title.trim();
        if (title.isEmpty()) { Cli.err("标题不能为空"); Cli.pause(in); return; }
        a.setTitle(title);

        String catChoice = Cli.promptCmd(in, "活动类别（1德育/2智育/3体育/4美育/5劳育/6拓展）");
        if (catChoice == null) return;
        String[] cats = {"DE", "INT", "PE", "AE", "LE", "X"};
        int ci;
        try { ci = Integer.parseInt(catChoice) - 1; } catch (NumberFormatException e) { ci = -1; }
        if (ci < 0 || ci >= cats.length) { Cli.err("无效类别"); Cli.pause(in); return; }
        a.setCategoryCode(cats[ci]);

        String timeTxt = Cli.input(in, "活动时间（年-月-日 时:分，如 2026-12-30 09:00）");
        if (timeTxt == null) return;
        LocalDateTime time;
        try { time = LocalDateTime.parse(timeTxt.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")); }
        catch (DateTimeParseException e) { Cli.err("时间格式应为 年-月-日 时:分"); Cli.pause(in); return; }
        a.setEventTime(time);

        String loc = Cli.input(in, "活动地点");
        if (loc == null) return;
        a.setLocation(loc.trim());

        String ruleDesc = Cli.input(in, "计分规则说明");
        if (ruleDesc == null) return;
        a.setRuleDesc(ruleDesc.trim());

        switch (type) {
            case "Lecture" -> {
                String h = Cli.promptCmd(in, "讲座时长（小时）");
                if (h == null) return;
                try { ((Lecture) a).setHours(Double.parseDouble(h)); }
                catch (NumberFormatException e) { Cli.err("时长必须是数字"); Cli.pause(in); return; }
            }
            case "Volunteer" -> {
                String h = Cli.promptCmd(in, "服务时长（小时）");
                if (h == null) return;
                try { ((Volunteer) a).setServiceHours(Double.parseDouble(h)); }
                catch (NumberFormatException e) { Cli.err("时长必须是数字"); Cli.pause(in); return; }
            }
            case "Competition" -> {
                String lv = Cli.promptCmd(in, "竞赛级别（1校级/2省级/3国家级）");
                String aw = Cli.promptCmd(in, "获奖等级（1一等奖/2二等奖/3三等奖）");
                if (lv == null || aw == null) return;
                String[] levels = {"校级", "省级", "国家级"};
                String[] awards = {"一等奖", "二等奖", "三等奖"};
                int li, ai;
                try { li = Integer.parseInt(lv) - 1; ai = Integer.parseInt(aw) - 1; }
                catch (NumberFormatException e) { li = ai = -1; }
                if (li < 0 || li >= 3 || ai < 0 || ai >= 3) {
                    Cli.err("级别或奖项无效"); Cli.pause(in); return;
                }
                ((Competition) a).setLevel(levels[li]);
                ((Competition) a).setAward(awards[ai]);
            }
            default -> {
                String s = Cli.promptCmd(in, "预估积分（分）");
                if (s == null) return;
                try { a.setEstimatedScore(Double.parseDouble(s)); }
                catch (NumberFormatException e) { Cli.err("积分必须是数字"); Cli.pause(in); return; }
            }
        }

        double score = a.calcScore();
        a.setEstimatedScore(score);
        if (score <= 0) { Cli.err("估算积分必须大于 0"); Cli.pause(in); return; }

        Cli.clear();
        Cli.banner("发布预览", "确认后写入数据库并发布");
        Cli.breadcrumb("管理端", "发布活动", "预览");
        Cli.keyValue(new String[][]{
                {"活动标题", a.getTitle()},
                {"活动类型", a.getTypeName()},
                {"所属类别", Activity.categoryNameOf(a.getCategoryCode())},
                {"活动时间", a.getEventTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))},
                {"活动地点", a.getLocation()},
                {"计分规则", a.getRuleDesc()},
                {"估算积分", fmt(BigDecimal.valueOf(score)) + "分"},
                {"发布状态", "已发布"}
        });
        String confirm = Cli.promptCmd(in, "确认发布？（y 发布 / 其他取消）");
        if (confirm == null || !confirm.equals("y")) { Cli.info("已取消"); Cli.pause(in); return; }
        try {
            long id = activityDao.publish(a);
            Cli.ok("发布成功，活动编号 " + (id > 0 ? id : "—"));
        } catch (SQLException e) {
            Cli.err("发布失败：" + (e.getMessage() == null ? "数据库错误" : e.getMessage()));
        }
        Cli.pause(in);
    }

    /** M01 删除活动：先列出活动选编号，再选择下架（保留数据）或彻底删除（清关联） */
    private void deleteActivity(Scanner in) throws SQLException {
        List<Activity> list = activityDao.listAll();
        Cli.clear();
        Cli.banner("删除活动", "共 " + list.size() + " 条 · 输入编号选择要处理的活动");
        Cli.breadcrumb("管理端", "删除活动");
        String[][] rows = new String[list.size()][];
        for (int i = 0; i < list.size(); i++) {
            Activity a = list.get(i);
            rows[i] = new String[]{String.valueOf(a.getId()), a.getTitle(),
                    a.getCategoryName(), a.getTypeName(), statusName(a.getStatus())};
        }
        Cli.table(new String[]{"编号", "活动标题", "类别", "类型", "状态"}, rows);
        if (list.isEmpty()) { Cli.info("暂无活动可删除"); Cli.pause(in); return; }

        String raw = Cli.input(in, "活动编号（b 返回）");
        if (raw == null) return;
        raw = raw.trim();
        if (raw.equalsIgnoreCase("b") || raw.isEmpty()) return;
        long id;
        try { id = Long.parseLong(raw); }
        catch (NumberFormatException e) { Cli.err("编号必须是数字"); Cli.pause(in); return; }
        Activity target = null;
        for (Activity a : list) if (a.getId() == id) { target = a; break; }
        if (target == null) { Cli.err("未找到编号 " + id + " 的活动"); Cli.pause(in); return; }

        int[] refs = activityDao.countRefs(id);
        int totalRefs = refs[0] + refs[1] + refs[2];
        Cli.clear();
        Cli.banner("删除活动 · 确认", "请选择处理方式");
        Cli.breadcrumb("管理端", "删除活动", "确认");
        Cli.keyValue(new String[][]{
                {"活动编号", String.valueOf(target.getId())},
                {"活动标题", target.getTitle()},
                {"活动类型", target.getTypeName()},
                {"所属类别", target.getCategoryName()},
                {"活动时间", target.getEventTime() == null ? "—"
                        : target.getEventTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))},
                {"估算积分", fmt(BigDecimal.valueOf(target.getEstimatedScore())) + "分"},
                {"关联记录", totalRefs + " 条（流水 " + refs[0] + " / 参与 " + refs[1] + " / 提醒 " + refs[2] + "）"}
        }, true);
        Cli.section("处理方式");
        Cli.item("1", "下架活动", "改为待发布，学生端不可见，流水与参与记录保留");
        Cli.item("2", "彻底删除", "连同上表中的关联记录一起删除，会改变学生积分统计");
        Cli.item("b", "取消", "返回管理端");
        String mode = Cli.promptCmd(in, "处理方式（1/2/b）");
        if (mode == null || mode.equals("b") || mode.isEmpty()) return;
        if (!mode.equals("1") && !mode.equals("2")) {
            Cli.err("无效选择，请输入 1 / 2 / b"); Cli.pause(in); return;
        }
        String confirm = Cli.promptCmd(in, mode.equals("1")
                ? "确认下架？（y 下架 / 其他取消）" : "确认彻底删除且不可恢复？（y 删除 / 其他取消）");
        if (confirm == null || !confirm.equals("y")) { Cli.info("已取消"); Cli.pause(in); return; }

        try {
            if (mode.equals("1")) {
                activityDao.unpublish(id);
                Cli.ok("已下架活动 " + id + "，学生端不再可见");
            } else {
                activityDao.deleteById(id);
                Cli.ok("已彻底删除活动 " + id + " 及其 " + totalRefs + " 条关联记录");
            }
        } catch (SQLException e) {
            Cli.err("操作失败：" + (e.getMessage() == null ? "数据库错误" : e.getMessage()));
        }
        Cli.pause(in);
    }

    /** M04 积分审核：待审核流水通过/驳回，写 audit_log；可查看最近审核记录 */
    private void auditPage(Scanner in) throws SQLException {
        ScoreRecordDao recordDao = new ScoreRecordDao();
        AuditLogDao logDao = new AuditLogDao();
        while (true) {
            List<ScoreRecordDao.Pending> pending = recordDao.listPending();
            List<AuditLogDao.Row> history = logDao.recent(5);
            Cli.clear();
            Cli.banner("积分审核", "待审核 " + pending.size() + " 条 · 仅通过后计入达标");
            Cli.breadcrumb("管理端", "积分审核");
            Cli.section("待审核流水");
            if (pending.isEmpty()) {
                Cli.info("暂无待审核流水。学生端「报名参与活动」会生成待审核记录");
            } else {
                String[][] rows = new String[pending.size()][];
                for (int i = 0; i < pending.size(); i++) {
                    ScoreRecordDao.Pending p = pending.get(i);
                    rows[i] = new String[]{String.valueOf(p.id),
                            p.studentName == null ? p.studentNo : p.studentName + "(" + p.studentNo + ")",
                            Activity.categoryNameOf(p.categoryCode),
                            p.score.stripTrailingZeros().toPlainString() + "分",
                            p.activityTitle == null ? "手动录入" : p.activityTitle,
                            p.reason == null ? "—" : p.reason};
                }
                Cli.table(new String[]{"流水号", "学生", "类别", "积分", "来源活动", "事由"}, rows);
            }
            Cli.section("最近审核记录");
            if (history.isEmpty()) {
                Cli.info("暂无审核记录");
            } else {
                String[][] rows = new String[history.size()][];
                for (int i = 0; i < history.size(); i++) {
                    AuditLogDao.Row h = history.get(i);
                    rows[i] = new String[]{String.valueOf(h.recordId), h.studentNo,
                            Activity.categoryNameOf(h.categoryCode),
                            h.score.stripTrailingZeros().toPlainString() + "分",
                            h.action, h.comment == null ? "—" : h.comment};
                }
                Cli.table(new String[]{"流水号", "学号", "类别", "积分", "结果", "意见"}, rows);
            }
            Cli.item("1", "通过", "通过一条待审核流水");
            Cli.item("2", "驳回", "驳回一条待审核流水，需填原因");
            Cli.item("0", "返回上一级", "回到管理端菜单");
            String c = Cli.promptCmd(in, "操作（1通过/2驳回/0返回）");
            if (c == null || c.equals("0") || c.equals("b")) return;
            int status;
            if (c.equals("1")) status = 1;
            else if (c.equals("2")) status = 2;
            else { Cli.err("无效选择，请输入 1、2 或 0"); Cli.pause(in); continue; }
            String arg = Cli.input(in, "流水号");
            if (arg == null) return;
            long rid;
            try { rid = Long.parseLong(arg.trim()); }
            catch (NumberFormatException e) { Cli.err("流水号必须是数字"); Cli.pause(in); continue; }
            boolean exists = false;
            for (ScoreRecordDao.Pending p : pending) if (p.id == rid) { exists = true; break; }
            if (!exists) { Cli.err("未找到待审核流水 " + rid); Cli.pause(in); continue; }
            String comment;
            if (status == 2) {
                comment = Cli.input(in, "驳回原因");
                if (comment == null) return;
                if (comment.trim().isEmpty()) { Cli.err("驳回必须填写原因"); Cli.pause(in); continue; }
                comment = comment.trim();
            } else {
                comment = Cli.input(in, "审核意见（直接回车默认通过）");
                if (comment == null) return;
                if (comment.trim().isEmpty()) comment = "审核通过";
            }
            try {
                boolean ok = new ScoreService().audit(rid, status, 1L, comment);
                DbUtil.setAccount("radar_admin");
                if (ok) Cli.ok("流水 " + rid + " 已" + (status == 1 ? "通过" : "驳回") + "，审核记录已写入");
                else Cli.err("审核失败：流水状态已变更或不存在");
            } catch (SQLException e) {
                Cli.err("审核失败：" + (e.getMessage() == null ? "数据库错误" : e.getMessage()));
            }
            Cli.pause(in);
        }
    }

    /** M02 订阅管理：跨用户列出订阅并删除 */
    private void subscriptionAdminPage(Scanner in) throws SQLException {
        SubscriptionDao dao = new SubscriptionDao();
        while (true) {
            List<SubscriptionDao.Row> rows = dao.listAllWithUser();
            Cli.clear();
            Cli.banner("订阅管理", "共 " + rows.size() + " 条订阅关键词");
            Cli.breadcrumb("管理端", "订阅管理");
            if (rows.isEmpty()) {
                Cli.info("暂无订阅数据");
            } else {
                String[][] data = new String[rows.size()][];
                for (int i = 0; i < rows.size(); i++) {
                    SubscriptionDao.Row r = rows.get(i);
                    data[i] = new String[]{String.valueOf(r.id), r.username, r.keyword,
                            r.time == null ? "—" : r.time.toLocalDateTime()
                                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))};
                }
                Cli.table(new String[]{"编号", "学号", "关键词", "订阅时间"}, data);
            }
            Cli.item("d", "删除订阅", "删除一条订阅关键词");
            Cli.item("0", "返回上一级", "回到管理端菜单");
            String c = Cli.promptCmd(in, "操作（d/0）");
            if (c == null || c.equals("0") || c.equals("b")) return;
            if (c.equals("d")) {
                String arg = Cli.input(in, "订阅编号");
                if (arg == null) return;
                long id;
                try { id = Long.parseLong(arg.trim()); }
                catch (NumberFormatException e) { Cli.err("编号必须是数字"); Cli.pause(in); continue; }
                boolean exists = false;
                for (SubscriptionDao.Row r : rows) if (r.id == id) { exists = true; break; }
                if (!exists) { Cli.err("未找到编号 " + id); Cli.pause(in); continue; }
                int n = dao.deleteById(id);
                if (n > 0) Cli.ok("已删除订阅 " + id); else Cli.err("删除失败");
                Cli.pause(in);
            } else {
                Cli.err("无效选择"); Cli.pause(in);
            }
        }
    }

    /** M06 分类统计：六类积分分布、达标率（按学生类型分组） */
    private void categoryStatsPage(Scanner in) throws SQLException {
        Cli.clear();
        Cli.banner("分类统计", "六类积分分布 · 达标率按真实规则判定");
        Cli.breadcrumb("管理端", "分类统计");
        String sql = "SELECT student_type, COUNT(*) n, "
                   + "AVG(de_score) de, AVG(int_score) int_, AVG(pe_score) pe, "
                   + "AVG(ae_score) ae, AVG(le_score) le, AVG(x_score) x "
                   + "FROM student_profile GROUP BY student_type ORDER BY FIELD(student_type,'本科','专升本','研究生')";
        try (PreparedStatement ps = DbUtil.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            String[][] rows = new String[3][];
            int i = 0;
            while (rs.next() && i < 3) {
                rows[i++] = new String[]{rs.getString("student_type"), String.valueOf(rs.getInt("n")),
                        fmt(rs.getBigDecimal("de")), fmt(rs.getBigDecimal("int_")),
                        fmt(rs.getBigDecimal("pe")), fmt(rs.getBigDecimal("ae")),
                        fmt(rs.getBigDecimal("le")), fmt(rs.getBigDecimal("x"))};
            }
            Cli.section("各身份六类平均分（画像快照）");
            Cli.table(new String[]{"身份", "人数", "德育", "智育", "体育", "美育", "劳育", "X模块"}, rows);
        }

        // 达标率：从 score_record(status=1) 汇总，逐学生判定（复用策略类）
        String typeSql = "SELECT student_no, student_type FROM student_profile";
        int[] judged = {0, 0}, passed = {0, 0}; // [本科, 专升本]
        try (PreparedStatement ps = DbUtil.getConnection().prepareStatement(typeSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String type = rs.getString("student_type");
                int k = "本科".equals(type) ? 0 : "专升本".equals(type) ? 1 : -1;
                if (k < 0) continue;
                ScoreResult r = new ScoreService().judge(rs.getString("student_no"));
                if (r.isJudged()) { judged[k]++; if (r.isPassed()) passed[k]++; }
            }
        }
        Cli.section("达标率（按积分流水 status=1 判定）");
        String[][] rate = new String[2][];
        rate[0] = new String[]{"本科", String.valueOf(judged[0]), String.valueOf(passed[0]),
                judged[0] == 0 ? "—" : String.format("%.1f%%", passed[0] * 100.0 / judged[0])};
        rate[1] = new String[]{"专升本", String.valueOf(judged[1]), String.valueOf(passed[1]),
                judged[1] == 0 ? "—" : String.format("%.1f%%", passed[1] * 100.0 / judged[1])};
        Cli.table(new String[]{"身份", "参与判定", "达标人数", "达标率"}, rate);
        Cli.info("研究生只统计不判定；达标判定以审核通过的积分流水为准");
        Cli.pause(in);
    }

    /** 图表统计：按身份选择，字符条形图展示六类均分 / 分数段分布 + 达标率进度条 */
    private void chartStatsPage(List<StudentProfile> all, Scanner in) throws SQLException {
        while (true) {
            Cli.clear();
            Cli.banner("图表统计", "字符条形图 · 数据来自真实库");
            Cli.breadcrumb("管理端", "图表统计");
            Cli.item("1", "本科", "六类均分 / 分数段 / 达标率");
            Cli.item("2", "专升本", "六类均分 / 分数段 / 达标率");
            Cli.item("3", "研究生", "仅统计不判定");
            Cli.item("0", "返回上一级", "回到管理端菜单");
            String c = Cli.promptCmd(in, "选择身份（1/2/3/0）");
            if (c == null || c.equals("0") || c.equals("b")) return;
            String type = switch (c) {
                case "1" -> "本科";
                case "2" -> "专升本";
                case "3" -> "研究生";
                default -> null;
            };
            if (type == null) { Cli.err("无效选择，请输入 1~3 或 0"); Cli.pause(in); continue; }
            drawCharts(type, all, in);
        }
    }

    /** 绘制某身份的三张图表 */
    private void drawCharts(String type, List<StudentProfile> all, Scanner in) throws SQLException {
        List<StudentProfile> group = all.stream().filter(s -> type.equals(s.getStudentType())).toList();
        Cli.clear();
        Cli.banner("图表统计 · " + type, "共 " + group.size() + " 人 · 数值来自真实库");
        Cli.breadcrumb("管理端", "图表统计", type);

        // 一、六类平均分（画像快照）
        String[] cats = {"德育", "智育", "体育", "美育", "劳育", "X模块"};
        double[] sums = new double[6];
        for (StudentProfile s : group) {
            sums[0] += nvl(s.getDeScore()).doubleValue();
            sums[1] += nvl(s.getIntScore()).doubleValue();
            sums[2] += nvl(s.getPeScore()).doubleValue();
            sums[3] += nvl(s.getAeScore()).doubleValue();
            sums[4] += nvl(s.getLeScore()).doubleValue();
            sums[5] += nvl(s.getxScore()).doubleValue();
        }
        String[] catTexts = new String[6];
        double maxAvg = 0;
        for (int i = 0; i < 6; i++) {
            double avg = group.isEmpty() ? 0 : sums[i] / group.size();
            catTexts[i] = fmt(BigDecimal.valueOf(avg));
            maxAvg = Math.max(maxAvg, avg);
        }
        Cli.section("一、六类积分平均分（画像快照）");
        Cli.barChart(cats, sums2avg(sums, group.size()), catTexts, maxAvg, 32,
                new String[]{Cli.BLUE, Cli.TEAL, Cli.YELLOW, Cli.GREEN, Cli.MAUVE, Cli.RED}, false);

        // 二、达标率进度条（按审核通过流水判定）
        Cli.section("二、达标率（按积分流水 status=1 判定）");
        if ("研究生".equals(type)) {
            Cli.info("研究生只统计不判定，无达标率");
        } else {
            int judged = 0, passed = 0;
            for (StudentProfile s : group) {
                ScoreResult r = new ScoreService().judge(s.getStudentNo());
                if (r.isJudged()) { judged++; if (r.isPassed()) passed++; }
            }
            double rate = judged == 0 ? 0 : passed * 100.0 / judged;
            Cli.barChart(new String[]{"达标率"}, new double[]{rate},
                    new String[]{String.format("%.1f%%", rate)}, 100, 32,
                    new String[]{rate >= 50 ? Cli.GREEN : Cli.YELLOW}, true);
            Cli.info("达标 " + passed + " / 参与判定 " + judged + " 人");
        }

        // 三、合计分分数段分布（画像快照）
        Cli.section("三、合计积分分数段分布");
        int[] seg = new int[5]; // <50 / 50-99 / 100-149 / 150-199 / >=200
        for (StudentProfile s : group) {
            double t = totalOf(s).doubleValue();
            int k = t < 50 ? 0 : t < 100 ? 1 : t < 150 ? 2 : t < 200 ? 3 : 4;
            seg[k]++;
        }
        String[] segNames = {"0-49", "50-99", "100-149", "150-199", "≥200"};
        double[] segV = new double[5];
        String[] segText = new String[5];
        int maxSeg = 0;
        for (int i = 0; i < 5; i++) {
            segV[i] = seg[i]; segText[i] = String.valueOf(seg[i]); maxSeg = Math.max(maxSeg, seg[i]);
        }
        Cli.barChart(segNames, segV, segText, maxSeg, 32, null, false);

        Cli.pause(in, "按回车返回身份选择…");
    }

    /** 把六类累加和换算为平均值数组 */
    private static double[] sums2avg(double[] sums, int n) {
        double[] out = new double[sums.length];
        for (int i = 0; i < sums.length; i++) out[i] = n == 0 ? 0 : sums[i] / n;
        return out;
    }

    /** M07 用户管理：分页查询用户、启停、角色调整 */
    private void userManagePage(Scanner in) throws SQLException {
        UserDao dao = new UserDao();
        final int size = 10;
        int page = 1;
        String keyword = "";
        Integer statusFilter = null;
        while (true) {
            int totalRecords = dao.count(keyword, statusFilter);
            int total = Math.max(1, (totalRecords + size - 1) / size);
            if (page > total) page = total;
            List<User> users = dao.listPage(keyword, statusFilter, size, (page - 1) * size);
            Cli.clear();
            Cli.banner("用户管理", "共 " + totalRecords + " 人 · 第 " + page + "/" + total + " 页");
            Cli.breadcrumb("管理端", "用户管理");
            String[][] rows = new String[users.size()][];
            for (int i = 0; i < users.size(); i++) {
                User u = users.get(i);
                rows[i] = new String[]{String.valueOf(u.getId()), u.getUsername(), u.getRole(),
                        u.getDbAccount(), u.getStatus() == 1 ? "启用" : "停用"};
            }
            Cli.table(new String[]{"编号", "用户名(学号)", "角色", "数据库账号", "状态"}, rows);
            Cli.item("q", "搜索学号", "输入学号片段筛选，回车清空");
            Cli.item("e", "启用/停用", "切换用户的启用状态");
            Cli.item("r", "切换角色", "切换用户的角色");
            Cli.item("n", "下一页", "p 上一页");
            Cli.item("0", "返回上一级", "回到管理端菜单");
            String c = Cli.promptCmd(in, "操作（q搜索/e启停/r角色/n翻页/0）");
            if (c == null || c.equals("0") || c.equals("b")) return;
            if (c.equals("q")) {
                String kw = Cli.input(in, "学号片段（直接回车清空）");
                if (kw == null) return;
                keyword = kw.trim(); page = 1;
            } else if (c.equals("n") && page < total) page++;
            else if (c.equals("p") && page > 1) page--;
            else if (c.equals("n") || c.equals("p")) Cli.info(c.equals("n") ? "已是最后一页" : "已是第一页");
            else if (c.equals("e") || c.equals("r")) {
                String arg = Cli.input(in, "用户编号");
                if (arg == null) return;
                long id;
                try { id = Long.parseLong(arg.trim()); }
                catch (NumberFormatException ex) { Cli.err("编号必须是数字"); Cli.pause(in); continue; }
                User target = null;
                for (User u : users) if (u.getId() == id) { target = u; break; }
                if (target == null) { Cli.err("当前页未找到编号 " + id); Cli.pause(in); continue; }
                if (id == 1L) { Cli.err("不能修改管理员自身"); Cli.pause(in); continue; }
                if (c.charAt(0) == 'e') {
                    int n = dao.setStatus(id, target.getStatus() == 1 ? 0 : 1);
                    if (n > 0) Cli.ok("用户 " + target.getUsername() + " 已" + (target.getStatus() == 1 ? "停用" : "启用"));
                    else Cli.err("操作失败");
                } else {
                    String newRole = "ADMIN".equals(target.getRole()) ? "USER" : "ADMIN";
                    String db = "ADMIN".equals(newRole) ? "radar_admin" : "radar_reader";
                    int n = dao.setRole(id, newRole, db);
                    if (n > 0) Cli.ok("用户 " + target.getUsername() + " 角色已切换为 " + newRole + "（" + db + "）");
                    else Cli.err("操作失败");
                }
                Cli.pause(in);
            } else {
                Cli.err("无效选择"); Cli.pause(in);
            }
        }
    }

    /** M08 数据源切换：选择 Fetcher 并发采集 + 去重入库，展示结果 */
    private void dataSourcePage(Scanner in) throws SQLException {
        List<Fetcher> fetchers = List.of(new MockFetcher(), new WebFetcher(), new WiseduFetcher());
        while (true) {
            Cli.clear();
            Cli.banner("数据源切换", "选择数据源执行并发采集 + 去重入库");
            Cli.breadcrumb("管理端", "数据源切换");
            Cli.info("当前活动总数：" + activityDao.listAll().size());
            Cli.section("可用数据源");
            for (int i = 0; i < fetchers.size(); i++) {
                Cli.item(String.valueOf(i + 1), fetchers.get(i).name(), "采集该来源活动");
            }
            Cli.item("0", "返回上一级", "回到管理端菜单");
            String c = Cli.promptCmd(in, "选择数据源（1/2/3/0）");
            if (c == null || c.equals("0") || c.equals("b")) return;
            int idx;
            try { idx = Integer.parseInt(c) - 1; } catch (NumberFormatException e) { idx = -1; }
            if (idx < 0 || idx >= fetchers.size()) { Cli.err("无效选择"); Cli.pause(in); continue; }
            Fetcher f = fetchers.get(idx);
            Cli.info("正在从「" + f.name() + "」采集…");
            java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(4);
            java.util.concurrent.Future<java.util.List<Activity>> fu = pool.submit(f::fetch);
            java.util.List<Activity> collected;
            try { collected = fu.get(); }
            catch (Exception e) { collected = java.util.List.of(); Cli.err("采集异常：" + e.getMessage()); }
            finally { pool.shutdown(); }
            int added = activityService.dedupAndSave(collected);
            DbUtil.setAccount("radar_admin");
            Cli.clear();
            Cli.banner("采集结果", "数据源 " + f.name());
            Cli.breadcrumb("管理端", "数据源切换", "结果");
            Cli.keyValue(new String[][]{
                    {"数据源", f.name()},
                    {"采集到", collected.size() + " 条"},
                    {"实际新增", added + " 条（按标题+时间去重）"},
                    {"当前总数", String.valueOf(activityDao.listAll().size())}
            }, true);
            Cli.pause(in);
        }
    }

    /** 积分规则页：真实 score_rule 配置 + 三套身份门槛 + 换算口径 */
    private void rulePage(Scanner in) throws SQLException {
        ScoreRuleDao dao = new ScoreRuleDao();
        String[] catCodes = {"DE", "INT", "PE", "AE", "LE", "X"};
        String[] catNames = {"德育", "智育", "体育", "美育", "劳育", "X模块"};
        String[] calcTypes = {"BY_HOURS", "BY_AWARD", "BY_SERVICE"};
        while (true) {
            List<ScoreRuleDao.Rule> rules = dao.listAll();
            Cli.clear();
            Cli.banner("积分规则", "20 积分 = 1 学分 · 判定以通过流水为准 · 共 " + rules.size() + " 条规则");
            Cli.breadcrumb("管理端", "积分规则");

            Cli.section("一、计分规则（来自积分规则表）");
            String[][] rows = new String[rules.size()][];
            for (int i = 0; i < rules.size(); i++) {
                ScoreRuleDao.Rule r = rules.get(i);
                rows[i] = new String[]{
                        String.valueOf(i + 1),
                        Activity.categoryNameOf(r.categoryCode),
                        r.ruleName,
                        calcTypeName(r.calcType),
                        fmt(r.minScore),
                        fmt(r.maxScore),
                        r.threshold == null ? "—" : fmt(r.threshold),
                        r.enabled ? "启用" : "停用"
                };
            }
            Cli.table(new String[]{"编号", "类别", "规则名称", "计分方式", "单次下限", "单次上限", "参考门槛", "状态"}, rows);

            Cli.section("二、达标门槛（策略类硬编码，数据库门槛仅参考）");
            Cli.table(new String[]{"身份", "分类门槛", "合计门槛"}, new String[][]{
                    {"本科", "德育≥40，智育/体育/美育/劳育各≥20", "≥200"},
                    {"专升本", "德育/美育/劳育各≥20", "≥100"},
                    {"研究生", "无", "只统计，不判定"}
            });

            Cli.section("三、换算与判定口径");
            Cli.keyValue(new String[][]{
                    {"积分换算", "20 积分 = 1 学分"},
                    {"流水口径", "仅统计积分流水表中审核通过的记录"},
                    {"缺口示例", "德育 16/40、体育 14/20、合计 120/200"},
                    {"必修/选修", "口径说明，不落字段；判定只按六类门槛与合计"}
            });

            Cli.item("a", "新增规则", "按引导录入计分规则");
            Cli.item("m", "修改规则", "修改一条已有规则");
            Cli.item("t", "启停规则", "启用或停用一条规则");
            Cli.item("d", "删除规则", "删除一条规则");
            Cli.item("0", "返回上一级", "回到管理端菜单");
            String c = Cli.promptCmd(in, "操作（a新增/m修改/t启停/d删除/0）");
            if (c == null || c.equals("0") || c.equals("b")) return;
            if (c.equals("a")) {
                ScoreRuleDao.Rule r = readRuleForm(in, null, catCodes, calcTypes);
                if (r == null) continue;
                int n = dao.insert(r);
                if (n > 0) Cli.ok("已新增规则：" + r.ruleName); else Cli.err("新增失败，规则名可能重复");
                Cli.pause(in);
            } else if (c.equals("m") || c.equals("t") || c.equals("d")) {
                String arg = Cli.input(in, "规则编号");
                if (arg == null) return;
                int idx = -1;
                try { idx = Integer.parseInt(arg.trim()) - 1; } catch (NumberFormatException ignored) { }
                if (idx < 0 || idx >= rules.size()) {
                    Cli.err("无效编号，请输入列表中的编号"); Cli.pause(in); continue;
                }
                ScoreRuleDao.Rule old = rules.get(idx);
                char op = c.charAt(0);
                if (op == 't') {
                    int n = dao.toggle(old.ruleName);
                    if (n > 0) Cli.ok("规则「" + old.ruleName + "」已" + (old.enabled ? "停用" : "启用"));
                    else Cli.err("操作失败");
                } else if (op == 'd') {
                    int n = dao.delete(old.ruleName);
                    if (n > 0) Cli.ok("已删除规则：" + old.ruleName); else Cli.err("删除失败");
                } else {
                    ScoreRuleDao.Rule r = readRuleForm(in, old, catCodes, calcTypes);
                    if (r == null) continue;
                    int n = dao.update(r);
                    if (n > 0) Cli.ok("已修改规则：" + r.ruleName); else Cli.err("修改失败");
                }
                Cli.pause(in);
            } else {
                Cli.err("无效选择"); Cli.pause(in);
            }
        }
    }

    /** 读取规则表单；old 非空时作为修改前值回填 */
    private ScoreRuleDao.Rule readRuleForm(Scanner in, ScoreRuleDao.Rule old,
                                           String[] catCodes, String[] calcTypes) {
        ScoreRuleDao.Rule r = new ScoreRuleDao.Rule();
        String name = Cli.input(in, "规则名称" + (old == null ? "" : "（回车保留 " + old.ruleName + "）"));
        if (name == null) return null;
        r.ruleName = name.trim().isEmpty() && old != null ? old.ruleName : name.trim();
        if (r.ruleName.isEmpty()) { Cli.err("规则名称不能为空"); Cli.pause(in); return null; }

        String catChoice = Cli.promptCmd(in, "适用类别（1德育/2智育/3体育/4美育/5劳育/6拓展）");
        if (catChoice == null) return null;
        int ci;
        try { ci = Integer.parseInt(catChoice) - 1; } catch (NumberFormatException e) { ci = -1; }
        if (ci < 0 || ci >= catCodes.length) { Cli.err("无效类别"); Cli.pause(in); return null; }
        r.categoryCode = catCodes[ci];

        String calcChoice = Cli.promptCmd(in, "计分方式（1按时长/2按奖项/3按服务参与）");
        if (calcChoice == null) return null;
        int ki;
        try { ki = Integer.parseInt(calcChoice) - 1; } catch (NumberFormatException e) { ki = -1; }
        if (ki < 0 || ki >= calcTypes.length) { Cli.err("无效计分方式"); Cli.pause(in); return null; }
        r.calcType = calcTypes[ki];

        String minTxt = Cli.input(in, "单次下限");
        String maxTxt = Cli.input(in, "单次上限");
        String thTxt = Cli.input(in, "参考门槛（可留空）");
        if (minTxt == null || maxTxt == null || thTxt == null) return null;
        try {
            r.minScore = new BigDecimal(minTxt.trim());
            r.maxScore = new BigDecimal(maxTxt.trim());
            r.threshold = thTxt.trim().isEmpty() ? null : new BigDecimal(thTxt.trim());
        } catch (NumberFormatException e) { Cli.err("分值必须是数字"); Cli.pause(in); return null; }
        r.enabled = old == null || old.enabled;
        return r;
    }

    /** 计分方式中文名 */
    private static String calcTypeName(String calcType) {
        if (calcType == null) return "—";
        switch (calcType.trim().toUpperCase()) {
            case "BY_HOURS":   return "按时长";
            case "BY_AWARD":   return "按奖项";
            case "BY_SERVICE": return "按服务/参与";
            default:           return calcType;
        }
    }

    /** 活动分页表：n/p 翻页，b 返回 */
    private void pageActivities(List<Activity> list, Scanner in) {
        final int size = 10;
        int total = Math.max(1, (list.size() + size - 1) / size);
        int page = 1;
        while (true) {
            Cli.clear();
            Cli.banner("全部活动", "共 " + list.size() + " 条 · 第 " + page + "/" + total + " 页");
            Cli.breadcrumb("管理端", "全部活动");
            int from = (page - 1) * size, to = Math.min(from + size, list.size());
            String[][] rows = new String[to - from][];
            for (int i = from; i < to; i++) {
                Activity a = list.get(i);
                rows[i - from] = new String[]{String.valueOf(a.getId()), a.getTitle(),
                        a.getCategoryName(), a.getEstimatedScore() + "分", a.getTypeName(), statusName(a.getStatus())};
            }
            Cli.table(new String[]{"编号", "活动标题", "类别", "估值", "类型", "状态"}, rows);
            Cli.footer("n 下一页 · p 上一页 · b 返回", "第 " + page + "/" + total + " 页 · 显示 " + (from + 1) + "-" + to + " / " + list.size());
            String c = Cli.promptCmd(in, "翻页 / 返回（n/p/b）");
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
            Cli.breadcrumb("管理端", "学生画像");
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
            String c = Cli.promptCmd(in, "翻页 / 返回（n/p/b）");
            if (c == null || c.equals("b") || c.isEmpty()) return;
            if (c.equals("n") && page < total) page++;
            else if (c.equals("p") && page > 1) page--;
            else if (c.equals("n")) Cli.info("已是最后一页");
            else if (c.equals("p")) Cli.info("已是第一页");
        }
    }

    /** 活动发布状态中文名 */
    private static String statusName(int status) {
        return switch (status) {
            case 1 -> "已发布";
            case 2 -> "已结束";
            default -> "待发布";
        };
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
