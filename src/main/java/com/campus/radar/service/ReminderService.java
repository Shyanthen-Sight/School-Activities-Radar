package com.campus.radar.service;

import com.campus.radar.dao.NotifiedRecordDao;
import com.campus.radar.dao.ReminderRuleDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.notify.Notifier;
import com.campus.radar.notify.ConsoleNotifier;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * 新活动提醒服务（F05：定时扫描 + 三层过滤 + 按天去重）。
 * 三层过滤：类别 → 最低分值 → 关键词；同活动同用户当天只提醒一次，跨天可再提醒。
 */
public class ReminderService {
    private final ReminderRuleDao ruleDao;
    private final NotifiedRecordDao notifiedDao;
    private final Notifier notifier;

    public ReminderService() { this(new ReminderRuleDao(), new NotifiedRecordDao(), new ConsoleNotifier()); }
    public ReminderService(ReminderRuleDao ruleDao, NotifiedRecordDao notifiedDao, Notifier notifier) {
        this.ruleDao = ruleDao;
        this.notifiedDao = notifiedDao;
        this.notifier = notifier;
    }

    /** 活动是否命中某条规则的三层过滤 */
    public boolean hitRule(ReminderRuleDao.Rule rule, Activity a) {
        if (rule.categoryCode != null && !rule.categoryCode.isBlank()
                && !rule.categoryCode.equals(a.getCategoryCode())) return false;
        BigDecimal score = BigDecimal.valueOf(a.calcScore());
        if (rule.minScore != null && score.compareTo(rule.minScore) < 0) return false;
        if (rule.keyword != null && !rule.keyword.isBlank()) {
            String text = (a.getTitle() == null ? "" : a.getTitle())
                        + (a.getType() == null ? "" : a.getType())
                        + (a.getTypeName() == null ? "" : a.getTypeName())
                        + (a.getLocation() == null ? "" : a.getLocation());
            if (!text.contains(rule.keyword)) return false;
        }
        return true;
    }

    /** 扫描候选活动，命中规则且当天未提醒过的发出通知并落去重记录；返回提醒条数 */
    public int scanAndRemind(long userId, String receiver, List<Activity> candidates) throws SQLException {
        List<ReminderRuleDao.Rule> rules = ruleDao.listEnabled(userId);
        LocalDate today = LocalDate.now();
        int count = 0;
        for (Activity a : candidates) {
            boolean hit = false;
            for (ReminderRuleDao.Rule rule : rules) {
                if (hitRule(rule, a)) { hit = true; break; }
            }
            if (!hit) continue;
            if (a.getId() > 0 && notifiedDao.existsToday(a.getId(), userId, today)) continue;
            notifier.send(receiver, "新活动：" + a.getTitle() + "（" + a.calcScore() + "分）");
            if (a.getId() > 0) notifiedDao.record(a.getId(), userId, today);
            count++;
        }
        return count;
    }
}
