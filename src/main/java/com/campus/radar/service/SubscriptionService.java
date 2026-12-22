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
            || contains(a.getLocation(), keyword);
    }

    private boolean contains(String text, String kw) {
        return text != null && text.contains(kw);
    }

    /** 用户订阅的所有关键词中，任一命中即入选 */
    public List<Activity> match(long userId, List<Activity> activities) throws SQLException {
        List<String> keywords = subscriptionDao.listKeywords(userId);
        List<Activity> result = new ArrayList<>();
        for (Activity a : activities) {
            for (String kw : keywords) {
                if (matches(kw, a)) { result.add(a); break; }
            }
        }
        return result;
    }
}
