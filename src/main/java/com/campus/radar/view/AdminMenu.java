package com.campus.radar.view;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.dao.ScoreRuleDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.entity.ActivityFactory;
import com.campus.radar.entity.Competition;
import com.campus.radar.entity.Lecture;
import com.campus.radar.entity.Volunteer;
import com.campus.radar.model.StudentProfile;
import com.campus.radar.service.ActivityService;
import com.campus.radar.service.ScoreResult;
import com.campus.radar.service.ScoreRuleFactory;
import com.campus.radar.service.ScoreSummary;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
            Cli.banner("管理端 · 控制台", "活动管理 / 学生档案 / 计分规则");
            Cli.breadcrumb("管理端");
            Cli.item("1", "全部活动", "按编号列出");
            Cli.item("2", "按积分排序", "高积分优先");
            Cli.item("3", "学生画像", "分页列出全部真实学生");
            Cli.item("4", "按学号查询", "输入 12 位学号查档案");
            Cli.item("5", "积分规则", "六类规则口径说明");
            Cli.item("6", "发布活动", "录入并发布新活动");
            Cli.item("7", "删除活动", "下架或彻底删除");
            Cli.item("0", "退出登录", "返回登录页");
            Cli.footer("输入编号选择", "管理员 · 系统控制台");

            String c = Cli.promptCmd(in, "请选择功能（0~7）");
            if (c == null) { Cli.info("输入结束，已退出管理端"); return; }
            switch (c) {
                case "1" -> pageActivities(activityDao.listAll(), in);
                case "2" -> pageActivities(activityService.sortByScore(activityDao.listAll()), in);
                case "3" -> pageStudents(all, in);
                case "4" -> queryStudent(all, in);
                case "5" -> rulePage(in);
                case "6" -> publishActivity(in);
                case "7" -> deleteActivity(in);
                case "0", "b" -> { Cli.clear(); Cli.ok("已退出管理端"); System.out.println(); return; }
                default -> { Cli.err("无效选择，请输入 0~7"); Cli.pause(in); }
            }
        }
    }

    /** 按学号精确查询学生档案（主菜单直达） */
    private void queryStudent(List<StudentProfile> all, Scanner in) throws SQLException {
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

    /** 积分规则页：真实 score_rule 配置 + 三套身份门槛 + 换算口径 */
    private void rulePage(Scanner in) throws SQLException {
        List<ScoreRuleDao.Rule> rules = new ScoreRuleDao().listAll();
        Cli.clear();
        Cli.banner("积分规则", "20 积分 = 1 学分 · 判定以通过流水为准 · 共 " + rules.size() + " 条规则");
        Cli.breadcrumb("管理端", "积分规则");

        Cli.section("一、计分规则（来自积分规则表）");
        String[][] rows = new String[rules.size()][];
        for (int i = 0; i < rules.size(); i++) {
            ScoreRuleDao.Rule r = rules.get(i);
            rows[i] = new String[]{
                    Activity.categoryNameOf(r.categoryCode),
                    r.ruleName,
                    calcTypeName(r.calcType),
                    fmt(r.minScore),
                    fmt(r.maxScore),
                    r.threshold == null ? "—" : fmt(r.threshold),
                    r.enabled ? "启用" : "停用"
            };
        }
        Cli.table(new String[]{"类别", "规则名称", "计分方式", "单次下限", "单次上限", "参考门槛", "状态"}, rows);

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
        Cli.pause(in);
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
