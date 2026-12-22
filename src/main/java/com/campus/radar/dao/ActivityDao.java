package com.campus.radar.dao;

import com.campus.radar.db.DbUtil;
import com.campus.radar.entity.Activity;
import com.campus.radar.entity.ActivityFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ActivityDao {
    /**
     * F01 采集 + F03 算分：从库读活动，经工厂转成对应子类对象。
     * 多态体现在：工厂返回 Activity 父类引用，summary() 内部调 calcScore() 自动分派到子类。
     */
    public List<Activity> listAll() throws SQLException {
        String sql = "SELECT id, title, source, type, category_code, event_time, "
                   + "location, rule_desc, estimated_score FROM activity ORDER BY id";
        List<Activity> list = new ArrayList<>();
        Connection c = DbUtil.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                // 工厂按 type 造出对应子类（Lecture / Competition / Volunteer）
                Activity a = ActivityFactory.create(rs.getString("type"));
                a.setId(rs.getLong("id"));
                a.setTitle(rs.getString("title"));
                a.setType(rs.getString("type"));
                a.setSource(rs.getString("source"));
                a.setCategoryCode(rs.getString("category_code"));
                Timestamp ts = rs.getTimestamp("event_time");
                if (ts != null) a.setEventTime(ts.toLocalDateTime());
                a.setLocation(rs.getString("location"));
                a.setRuleDesc(rs.getString("rule_desc"));
                // 库里只有结果分，填进兜底字段
                a.setEstimatedScore(rs.getBigDecimal("estimated_score").doubleValue());
                list.add(a);
            }
        }
        return list;
    }
}
