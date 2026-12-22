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
        public String categoryCode;
        public BigDecimal minScore;
        public String keyword;
    }

    public List<Rule> listEnabled(long userId) throws SQLException {
        List<Rule> list = new ArrayList<>();
        String sql = "SELECT category_code, min_score, keyword FROM reminder_rule "
                   + "WHERE user_id = ? AND enabled = 1 ORDER BY id";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Rule r = new Rule();
                    r.categoryCode = rs.getString("category_code");
                    r.minScore = rs.getBigDecimal("min_score");
                    r.keyword = rs.getString("keyword");
                    list.add(r);
                }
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
