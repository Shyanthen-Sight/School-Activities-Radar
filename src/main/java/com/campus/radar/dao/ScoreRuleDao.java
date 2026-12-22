package com.campus.radar.dao;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 积分规则 DAO：读取 score_rule 表，供管理端「积分规则」页展示真实配置 */
public class ScoreRuleDao extends BaseDao {

    public static class Rule {
        public String categoryCode;
        public String ruleName;
        public String calcType;
        public BigDecimal minScore;
        public BigDecimal maxScore;
        public BigDecimal threshold;
        public boolean enabled;
    }

    /** 按类别顺序读取全部规则（含停用项） */
    public List<Rule> listAll() throws SQLException {
        List<Rule> list = new ArrayList<>();
        String sql = "SELECT category_code, rule_name, calc_type, min_score, max_score, threshold, enabled "
                   + "FROM score_rule ORDER BY FIELD(category_code,'DE','INT','PE','AE','LE','X'), id";
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Rule r = new Rule();
                r.categoryCode = rs.getString("category_code");
                r.ruleName = rs.getString("rule_name");
                r.calcType = rs.getString("calc_type");
                r.minScore = rs.getBigDecimal("min_score");
                r.maxScore = rs.getBigDecimal("max_score");
                r.threshold = rs.getBigDecimal("threshold");
                r.enabled = rs.getInt("enabled") == 1;
                list.add(r);
            }
        }
        return list;
    }

    /** 新增规则 */
    public int insert(Rule r) throws SQLException {
        String sql = "INSERT INTO score_rule(category_code, rule_name, calc_type, min_score, max_score, threshold, enabled) "
                   + "VALUES(?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, r.categoryCode);
            ps.setString(2, r.ruleName);
            ps.setString(3, r.calcType);
            ps.setBigDecimal(4, r.minScore);
            ps.setBigDecimal(5, r.maxScore);
            ps.setBigDecimal(6, r.threshold);
            ps.setInt(7, r.enabled ? 1 : 0);
            return ps.executeUpdate();
        }
    }

    /** 修改规则（按规则名称定位，名称唯一） */
    public int update(Rule r) throws SQLException {
        String sql = "UPDATE score_rule SET category_code=?, calc_type=?, min_score=?, max_score=?, threshold=?, enabled=? "
                   + "WHERE rule_name=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, r.categoryCode);
            ps.setString(2, r.calcType);
            ps.setBigDecimal(3, r.minScore);
            ps.setBigDecimal(4, r.maxScore);
            ps.setBigDecimal(5, r.threshold);
            ps.setInt(6, r.enabled ? 1 : 0);
            ps.setString(7, r.ruleName);
            return ps.executeUpdate();
        }
    }

    /** 删除规则（按规则名称） */
    public int delete(String ruleName) throws SQLException {
        String sql = "DELETE FROM score_rule WHERE rule_name = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, ruleName);
            return ps.executeUpdate();
        }
    }

    /** 切换启用状态 */
    public int toggle(String ruleName) throws SQLException {
        String sql = "UPDATE score_rule SET enabled = 1 - enabled WHERE rule_name = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, ruleName);
            return ps.executeUpdate();
        }
    }
}
