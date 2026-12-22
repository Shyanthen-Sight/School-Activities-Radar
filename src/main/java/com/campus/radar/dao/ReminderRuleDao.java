package com.campus.radar.dao;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 提醒规则 DAO（F05：类别 + 最低分值 + 关键词三层过滤） */
public class ReminderRuleDao extends BaseDao {

    public static class Rule {
        public long id;
        public long userId;
        public String categoryCode;
        public BigDecimal minScore;
        public String keyword;
        public boolean enabled;
    }

    /** 列出用户全部规则（含停用），带编号供界面删除/启停 */
    public List<Rule> listAll(long userId) throws SQLException {
        List<Rule> list = new ArrayList<>();
        String sql = "SELECT id, user_id, category_code, min_score, keyword, enabled "
                   + "FROM reminder_rule WHERE user_id = ? ORDER BY id";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(row(rs));
            }
        }
        return list;
    }

    private static Rule row(ResultSet rs) throws SQLException {
        Rule r = new Rule();
        r.id = rs.getLong("id");
        r.userId = rs.getLong("user_id");
        r.categoryCode = rs.getString("category_code");
        r.minScore = rs.getBigDecimal("min_score");
        r.keyword = rs.getString("keyword");
        r.enabled = rs.getInt("enabled") == 1;
        return r;
    }

    /** 删除用户的一条规则（按 id + user_id 双条件隔离） */
    public int delete(long userId, long ruleId) throws SQLException {
        String sql = "DELETE FROM reminder_rule WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, ruleId);
            ps.setLong(2, userId);
            return ps.executeUpdate();
        }
    }

    /** 切换启用状态 */
    public int toggle(long userId, long ruleId) throws SQLException {
        String sql = "UPDATE reminder_rule SET enabled = 1 - enabled WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, ruleId);
            ps.setLong(2, userId);
            return ps.executeUpdate();
        }
    }

    public List<Rule> listEnabled(long userId) throws SQLException {
        List<Rule> list = new ArrayList<>();
        String sql = "SELECT id, user_id, category_code, min_score, keyword, enabled FROM reminder_rule "
                   + "WHERE user_id = ? AND enabled = 1 ORDER BY id";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(row(rs));
            }
        }
        return list;
    }

    public long add(long userId, String categoryCode, BigDecimal minScore, String keyword) throws SQLException {
        String sql = "INSERT INTO reminder_rule(user_id, category_code, min_score, keyword, enabled) "
                   + "VALUES(?,?,?,?,1)";
        try (PreparedStatement ps = conn().prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, categoryCode);
            ps.setBigDecimal(3, minScore);
            ps.setString(4, keyword);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
