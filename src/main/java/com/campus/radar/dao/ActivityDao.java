package com.campus.radar.dao;

import com.campus.radar.util.DbUtil;
import com.campus.radar.entity.Activity;
import com.campus.radar.entity.ActivityFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ActivityDao extends BaseDao {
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

    /**
     * F02 去重入库：依赖 activity 表唯一键 uk_title_time(title, event_time)。
     * 参数化 SQL + INSERT IGNORE，重复活动静默跳过；返回本次真实新增条数。
     */
    public int dedupInsert(List<Activity> list) throws SQLException {
        String sql = "INSERT IGNORE INTO activity(title, source, type, category_code, event_time, "
                   + "location, rule_desc, estimated_score, status) VALUES(?,?,?,?,?,?,?,?,1)";
        int added = 0;
        Connection c = conn();
        boolean oldAuto = c.getAutoCommit();
        c.setAutoCommit(false);   // 事务：整批要么全进要么全退
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Activity a : list) {
                ps.setString(1, a.getTitle());
                ps.setString(2, a.getSource());
                ps.setString(3, a.getType());
                ps.setString(4, a.getCategoryCode());
                LocalDateTime t = a.getEventTime();
                ps.setTimestamp(5, t == null ? null : Timestamp.valueOf(t));
                ps.setString(6, a.getLocation());
                ps.setString(7, a.getRuleDesc());
                ps.setBigDecimal(8, java.math.BigDecimal.valueOf(a.calcScore()));
                added += ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(oldAuto);
        }
        return added;
    }

    /** 已存在的活动标题+时间（供单元测试验证去重结果） */
    public int countByTitleAndTime(String title, LocalDateTime time) throws SQLException {
        String sql = "SELECT COUNT(*) FROM activity WHERE title = ? AND event_time = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setTimestamp(2, Timestamp.valueOf(time));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
