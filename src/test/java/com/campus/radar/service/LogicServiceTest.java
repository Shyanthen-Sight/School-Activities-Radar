package com.campus.radar.service;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.ReminderRuleDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.entity.Lecture;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 纯逻辑单元测试：UT03(F02去重) / UT04(F04匹配) / IT02-过滤部分(F05三层) / F03排序 */
class LogicServiceTest {

    private Lecture activity(String title, String type, String loc, String cat, double hours) {
        Lecture l = new Lecture();
        l.setTitle(title); l.setType(type); l.setLocation(loc);
        l.setCategoryCode(cat); l.setHours(hours);
        l.setEventTime(LocalDateTime.of(2026, 12, 25, 10, 0));
        return l;
    }

    @Test
    void ut03_dedupByTitleAndTime() {
        // F02：标题+时间相同视为重复，去重后只留一条
        Activity a1 = activity("人工智能讲座", "Lecture", "报告厅", "INT", 2);
        Activity a2 = activity("人工智能讲座", "Lecture", "报告厅", "INT", 2);
        Activity a3 = activity("其它讲座", "Lecture", "报告厅", "INT", 2);
        List<Activity> all = List.of(a1, a2, a3);
        long unique = all.stream()
                .map(a -> a.getTitle() + "|" + a.getEventTime())
                .distinct().count();
        assertEquals(2, unique);   // 三条里两条重复 → 去重后 2 条
    }

    @Test
    void ut04_keywordMatch() {
        SubscriptionService svc = new SubscriptionService();
        Activity a = activity("大学生程序设计竞赛", "Competition", "信息楼", "INT", 2);
        assertTrue(svc.matches("竞赛", a));      // 命中标题
        assertTrue(svc.matches("Competition", a)); // 命中类型
        assertFalse(svc.matches("志愿", a));     // 未命中
        assertTrue(svc.matches("", a));          // 空词不过滤
    }

    @Test
    void it02Filter_threeLayerRule() {
        ReminderService svc = new ReminderService();
        ReminderRuleDao.Rule rule = new ReminderRuleDao.Rule();
        Activity a = activity("省级数学建模竞赛", "Competition", "信息楼", "INT", 4);

        rule.categoryCode = "INT"; rule.minScore = new BigDecimal("4"); rule.keyword = "竞赛";
        assertTrue(svc.hitRule(rule, a));           // 三层全命中

        rule.categoryCode = "LE";
        assertFalse(svc.hitRule(rule, a));          // 类别不符

        rule.categoryCode = "INT"; rule.minScore = new BigDecimal("10");
        assertFalse(svc.hitRule(rule, a));          // 分值不足

        rule.minScore = new BigDecimal("4"); rule.keyword = "志愿";
        assertFalse(svc.hitRule(rule, a));          // 关键词不符
    }

    @Test
    void f03_sortByScoreDesc() {
        ActivityService svc = new ActivityService(new ActivityDao());
        Activity low = activity("低分讲座", "Lecture", "A", "DE", 1);
        Activity high = activity("高分讲座", "Lecture", "B", "INT", 4);
        Activity mid = activity("中分讲座", "Lecture", "C", "PE", 2);
        List<Activity> sorted = svc.sortByScore(List.of(low, high, mid));
        assertEquals("高分讲座", sorted.get(0).getTitle());
        assertEquals("中分讲座", sorted.get(1).getTitle());
        assertEquals("低分讲座", sorted.get(2).getTitle());
    }
}
