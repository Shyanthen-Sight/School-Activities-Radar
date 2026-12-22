package com.campus.radar.dao;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 积分流水 DAO（F06 入账 + F07 汇总，飞书 10.4 约束：只统计 status=1） */
public class ScoreRecordDao extends BaseDao {

    /** 按学号汇总六类通过分（status=1），返回 [DE,INT,PE,AE,LE,X] */
    public BigDecimal[] sumApprovedByStudent(String studentNo) throws SQLException {
        BigDecimal[] r = new BigDecimal[6];
        for (int i = 0; i < 6; i++) r[i] = BigDecimal.ZERO;
        String sql = "SELECT category_code, SUM(score) s FROM score_record "
                   + "WHERE student_no = ? AND status = 1 GROUP BY category_code";
        String[] codes = {"DE", "INT", "PE", "AE", "LE", "X"};
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, studentNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String code = rs.getString("category_code");
                    for (int i = 0; i < codes.length; i++) {
                        if (codes[i].equals(code)) { r[i] = rs.getBigDecimal("s"); break; }
                    }
                }
            }
        }
        return r;
    }

    /** F06 第 1 步：生成待审核流水（status=0），返回流水 id */
    public long insertPending(String studentNo, String categoryCode, Long activityId,
                              BigDecimal score, String reason) throws SQLException {
        String sql = "INSERT INTO score_record(student_no, category_code, activity_id, score, reason, status) "
                   + "VALUES(?,?,?,?,?,0)";
        try (PreparedStatement ps = conn().prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, studentNo);
            ps.setString(2, categoryCode);
            if (activityId == null) ps.setNull(3, java.sql.Types.BIGINT); else ps.setLong(3, activityId);
            ps.setBigDecimal(4, score);
            ps.setString(5, reason);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    /** F06 第 2 步：审核通过或驳回，更新 status（1 通过 / 2 驳回） */
    public boolean updateStatus(long recordId, int status) throws SQLException {
        String sql = "UPDATE score_record SET status = ? WHERE id = ? AND status = 0";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, status);
            ps.setLong(2, recordId);
            return ps.executeUpdate() == 1;
        }
    }
}
