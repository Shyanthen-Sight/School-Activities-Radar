package com.campus.radar.service;

import com.campus.radar.dao.SubscriptionDao;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 订阅管理业务测试：去重 / 空白拒绝 / 增删转发（用内存假 DAO，不碰数据库） */
class SubscriptionManageTest {

    /** 内存假 DAO：模拟某用户的关键词集合 */
    static class FakeDao extends SubscriptionDao {
        final List<String> store = new ArrayList<>();
        @Override public List<String> listKeywords(long userId) { return new ArrayList<>(store); }
        @Override public boolean exists(long userId, String keyword) { return store.contains(keyword); }
        @Override public long add(long userId, String keyword) { store.add(keyword); return store.size(); }
        @Override public int remove(long userId, String keyword) { return store.remove(keyword) ? 1 : 0; }
    }

    @Test
    void subscribeAddsTrimmedKeyword() throws SQLException {
        FakeDao dao = new FakeDao();
        SubscriptionService svc = new SubscriptionService(dao);
        assertTrue(svc.subscribe(1L, "  讲座  "));
        assertEquals(List.of("讲座"), dao.store);
    }

    @Test
    void subscribeRejectsBlankAndDuplicate() throws SQLException {
        FakeDao dao = new FakeDao();
        SubscriptionService svc = new SubscriptionService(dao);
        assertFalse(svc.subscribe(1L, "   "));
        assertTrue(svc.subscribe(1L, "竞赛"));
        assertFalse(svc.subscribe(1L, "竞赛"));  // 重复被拒
        assertEquals(1, dao.store.size());
    }

    @Test
    void unsubscribeRemovesOnlyExisting() throws SQLException {
        FakeDao dao = new FakeDao();
        SubscriptionService svc = new SubscriptionService(dao);
        svc.subscribe(1L, "志愿");
        assertFalse(svc.unsubscribe(1L, "不存在的词"));
        assertTrue(svc.unsubscribe(1L, "志愿"));
        assertTrue(dao.store.isEmpty());
    }
}
