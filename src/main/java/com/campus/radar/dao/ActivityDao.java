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
                   + "location, rule_desc, estimated_score, status FROM activity ORDER BY id";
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
                a.setStatus(rs.getInt("status"));
                list.add(a);
            }
        }
        return list;
    }

    /** 用户端可见：仅已发布活动（status=1） */
    public List<Activity> listPublished() throws SQLException {
        List<Activity> all = listAll();
        List<Activity> published = new ArrayList<>();
        for (Activity a : all) if (a.getStatus() == 1) published.add(a);
        return published;
    }

    /** M01 管理端发布活动：写入一条已发布（status=1）活动，返回新活动编号 */
    public long publish(Activity a) throws SQLException {
        String sql = "INSERT INTO activity(title, source, type, category_code, event_time, "
                   + "location, rule_desc, estimated_score, status) VALUES(?,?,?,?,?,?,?,?,1)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, a.getTitle());
            ps.setString(2, a.getSource() == null ? "admin" : a.getSource());
            ps.setString(3, a.getType());
            ps.setString(4, a.getCategoryCode());
            LocalDateTime t = a.getEventTime();
            ps.setTimestamp(5, t == null ? null : Timestamp.valueOf(t));
            ps.setString(6, a.getLocation());
            ps.setString(7, a.getRuleDesc());
            ps.setBigDecimal(8, java.math.BigDecimal.valueOf(a.calcScore()));
            ps.executeUpdate();
        }
        String idSql = "SELECT id FROM activity WHERE title = ? AND event_time = ? ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = conn().prepareStatement(idSql)) {
            ps.setString(1, a.getTitle());
            ps.setTimestamp(2, Timestamp.valueOf(a.getEventTime()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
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

    /** M01 活动下架：改为待发布（status=0），学生端不可见，历史流水保留 */
    public int unpublish(long id) throws SQLException {
        String sql = "UPDATE activity SET status = 0 WHERE id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate();
        }
    }

    /** 统计活动关联的子表记录数：积分流水 / 参与记录 / 已提醒记录 */
    public int[] countRefs(long id) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM score_record   WHERE activity_id = ?), "
                + "(SELECT COUNT(*) FROM participation  WHERE activity_id = ?), "
                + "(SELECT COUNT(*) FROM notified_record WHERE activity_id = ?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, id);
            ps.setLong(3, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2), rs.getInt(3)};
            }
        }
        return new int[]{0, 0, 0};
    }

    /**
     * M01 彻底删除活动：事务内先清子表关联（审核记录→流水→参与→提醒），再删活动本体。
     * 注意：删除流水会影响学生积分统计，调用方需先向用户确认。
     */
    public boolean deleteById(long id) throws SQLException {
        Connection c = conn();
        boolean oldAuto = c.getAutoCommit();
        c.setAutoCommit(false);
        String[] sqls = {
                "DELETE FROM audit_log WHERE record_id IN (SELECT id FROM score_record WHERE activity_id = ?)",
                "DELETE FROM notified_record WHERE activity_id = ?",
                "DELETE FROM participation WHERE activity_id = ?",
                "DELETE FROM score_record WHERE activity_id = ?",
                "DELETE FROM activity WHERE id = ?"
        };
        try {
            for (String sql : sqls) {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
            }
            c.commit();
            return true;
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(oldAuto);
        }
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
