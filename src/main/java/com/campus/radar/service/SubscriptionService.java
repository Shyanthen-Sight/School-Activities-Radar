package com.campus.radar.service;

import com.campus.radar.dao.SubscriptionDao;
import com.campus.radar.entity.Activity;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 订阅匹配服务（F04：标题/类型/地点包含关键词；空关键词不过滤） */
public class SubscriptionService {
    private final SubscriptionDao subscriptionDao;

    public SubscriptionService() { this(new SubscriptionDao()); }
    public SubscriptionService(SubscriptionDao dao) { this.subscriptionDao = dao; }

    /** 单条关键词是否命中活动（UT04：命中入选；空词视为不过滤） */
    public boolean matches(String keyword, Activity a) {
        if (keyword == null || keyword.isBlank()) return true;
        return contains(a.getTitle(), keyword)
            || contains(a.getType(), keyword)
            || contains(a.getTypeName(), keyword)
            || contains(a.getLocation(), keyword);
    }

    private boolean contains(String text, String kw) {
        return text != null && text.contains(kw);
    }

    /** 用户订阅的所有关键词中，任一命中即入选 */
    public List<Activity> match(long userId, List<Activity> activities) throws SQLException {
        List<String> keywords = listKeywords(userId);
        List<Activity> result = new ArrayList<>();
        for (Activity a : activities) {
            for (String kw : keywords) {
                if (matches(kw, a)) { result.add(a); break; }
            }
        }
        return result;
    }

    /** 列出当前用户关键词 */
    public List<String> listKeywords(long userId) throws SQLException {
        return subscriptionDao.listKeywords(userId);
    }

    /** 新增订阅：返回 true 成功，false 表示空白/重复。关键词自动去空格。 */
    public boolean subscribe(long userId, String keyword) throws SQLException {
        if (keyword == null) return false;
        String kw = keyword.trim();
        if (kw.isEmpty() || subscriptionDao.exists(userId, kw)) return false;
        subscriptionDao.add(userId, kw);
        return true;
    }

    /** 删除订阅：返回 true 表示确实删掉一条 */
    public boolean unsubscribe(long userId, String keyword) throws SQLException {
        if (keyword == null || keyword.trim().isEmpty()) return false;
        return subscriptionDao.remove(userId, keyword.trim()) > 0;
    }
}
