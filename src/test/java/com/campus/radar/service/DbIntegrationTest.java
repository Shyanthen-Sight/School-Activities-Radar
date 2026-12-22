package com.campus.radar.service;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.ReminderRuleDao;
import com.campus.radar.dao.SubscriptionDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.entity.Lecture;
import com.campus.radar.notify.Notifier;
import com.campus.radar.util.DbUtil;
import com.campus.radar.fetch.MockFetcher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据库集成测试：UT10/UT11(F06 入账审核) / IT01(采集去重入库) / IT03(报名→入账→达标)。
 * 用 "UT-" 前缀标记测试数据，BeforeEach/AfterEach 清理，保证可重复运行。
 */
class DbIntegrationTest {
    private final ScoreService scoreService = new ScoreService();
    private final ActivityDao activityDao = new ActivityDao();

    @BeforeEach
    @AfterEach
    void clean() throws Exception {
        DbUtil.setAccount("radar_admin");
        Connection c = DbUtil.getConnection();
        c.prepareStatement("DELETE FROM audit_log WHERE comment LIKE 'UT-%'").executeUpdate();
        c.prepareStatement("DELETE FROM score_record WHERE reason LIKE 'UT-%'").executeUpdate();
        c.prepareStatement("DELETE FROM participation WHERE activity_id IN (SELECT id FROM activity WHERE title LIKE 'UT-%')").executeUpdate();
        c.prepareStatement("DELETE FROM notified_record WHERE activity_id IN (SELECT id FROM activity WHERE title LIKE 'UT-%')").executeUpdate();
        c.prepareStatement("DELETE FROM subscription WHERE keyword LIKE 'UT-%'").executeUpdate();
        c.prepareStatement("DELETE FROM reminder_rule WHERE keyword LIKE 'UT-%'").executeUpdate();
        c.prepareStatement("DELETE FROM activity WHERE title LIKE 'UT-%'").executeUpdate();
    }

    /** 记录通知次数的假 Notifier，用于断言提醒确实发出 */
    private static class CountingNotifier implements Notifier {
        final List<String> sent = new ArrayList<>();
        @Override public void send(String receiver, String message) { sent.add(message); }
    }

    private long insertTestActivity(String title) throws Exception {
        Lecture l = new Lecture();
        l.setTitle(title); l.setType("Lecture"); l.setCategoryCode("DE");
        l.setSource("test"); l.setHours(1);
        l.setEventTime(LocalDateTime.of(2026, 12, 28, 10, 0));
        List<Activity> one = List.of(l);
        new ActivityService(activityDao).dedupAndSave(one);
        // 查回自增 id
        Connection c = DbUtil.getConnection();
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM activity WHERE title = ?")) {
            ps.setString(1, title);
            try (var rs = ps.executeQuery()) { return rs.next() ? rs.getLong(1) : 0L; }
        }
    }

    @Test
    void ut10_applyThenApprove() throws Exception {
        long aid = insertTestActivity("UT-讲座-通过");
        long rid = scoreService.apply(aid, "232154101137", "DE", new BigDecimal("2.0"), "UT-10通过");
        assertTrue(rid > 0);
        assertTrue(scoreService.audit(rid, 1, 1L, "UT-10通过"));
        // 再次审核应失败（status 已不是 0）
        assertFalse(scoreService.audit(rid, 1, 1L, "UT-10重复"));
    }

    @Test
    void ut11_applyThenReject() throws Exception {
        long aid = insertTestActivity("UT-讲座-驳回");
        long rid = scoreService.apply(aid, "232154101137", "DE", new BigDecimal("2.0"), "UT-11驳回");
        assertTrue(scoreService.audit(rid, 2, 1L, "UT-11驳回"));
        assertFalse(scoreService.audit(rid, 2, 1L, "UT-11重复"));
    }

    @Test
    void it01_collectDedupAndSave() throws Exception {
        // 采集（验证线程池链路能跑通），但只用带 UT- 标记的临时活动入库，避免污染样例库
        ActivityService svc = new ActivityService(activityDao, List.of(new MockFetcher()));
        List<Activity> collected = svc.collect();
        assertTrue(collected.size() >= 3);   // F01：三个来源至少采集到 Mock 的 3 条

        Lecture l = new Lecture();
        l.setTitle("UT-IT01去重讲座"); l.setType("Lecture"); l.setCategoryCode("DE");
        l.setSource("test"); l.setHours(1);
        l.setEventTime(LocalDateTime.of(2026, 12, 29, 10, 0));
        int added = svc.dedupAndSave(List.of(l, l));  // 两条相同 → 去重后只入库 1 条
        assertEquals(1, added);                        // F02：唯一键去重生效
    }

    @Test
    void it03_applyAuditThenJudge() throws Exception {
        long aid = insertTestActivity("UT-讲座-达标");
        ScoreResult before = scoreService.judge("232154101137");
        BigDecimal beforeTotal = before.getTotal();
        long rid = scoreService.apply(aid, "232154101137", "DE", new BigDecimal("2.0"), "UT-13达标");
        scoreService.audit(rid, 1, 1L, "UT-13达标");
        ScoreResult after = scoreService.judge("232154101137");
        assertEquals(beforeTotal.add(new BigDecimal("2.0")), after.getTotal());
    }

    @Test
    void it02_subscribeMatchRemindThenDedup() throws Exception {
        DbUtil.setAccount("radar_admin");
        long userId = 361L;  // 测试学生（夏飞）
        SubscriptionDao subDao = new SubscriptionDao();
        ReminderRuleDao ruleDao = new ReminderRuleDao();
        subDao.add(userId, "UT-IT02");
        ruleDao.add(userId, "DE", new BigDecimal("0"), "UT-IT02");

        Lecture hit = new Lecture();
        hit.setTitle("UT-IT02命中讲座"); hit.setType("Lecture"); hit.setCategoryCode("DE");
        hit.setSource("test"); hit.setHours(1);
        hit.setEventTime(LocalDateTime.of(2026, 12, 30, 10, 0));
        assertEquals(1, activityDao.dedupInsert(List.of(hit)), "测试活动应成功入库 1 条");
        long hitId;
        try (PreparedStatement ps = DbUtil.getConnection().prepareStatement(
                "SELECT id FROM activity WHERE title='UT-IT02命中讲座'")) {
            try (var rs = ps.executeQuery()) { hitId = rs.next() ? rs.getLong(1) : 0L; }
        }
        hit.setId(hitId);
        assertTrue(hitId > 0, "应能查回测试活动 id");

        SubscriptionService subService = new SubscriptionService(subDao);
        assertTrue(subService.listKeywords(userId).stream().anyMatch(k -> k.contains("UT-IT02")),
                "订阅关键词应已存在");

        CountingNotifier notifier = new CountingNotifier();
        ReminderService reminder = new ReminderService(ruleDao, new com.campus.radar.dao.NotifiedRecordDao(), notifier);
        int first = reminder.scanAndRemind(userId, "test", List.of(hit));
        assertEquals(1, first, "首次扫描应命中并提醒 1 次");
        assertEquals(1, notifier.sent.size(), "应实际发出 1 条通知");

        int second = reminder.scanAndRemind(userId, "test", List.of(hit));
        assertEquals(0, second, "同日再次扫描应因去重不再提醒");
        assertEquals(1, notifier.sent.size(), "通知总数仍为 1");
    }
}
