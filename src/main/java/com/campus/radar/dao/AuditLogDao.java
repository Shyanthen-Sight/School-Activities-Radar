package com.campus.radar.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 审核记录 DAO（F06 第 2 步，写 audit_log） */
public class AuditLogDao extends BaseDao {

    public void insert(long recordId, long adminId, String action, String comment) throws SQLException {
        String sql = "INSERT INTO audit_log(record_id, admin_id, action, comment) VALUES(?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, recordId);
            ps.setLong(2, adminId);
            ps.setString(3, action);
            ps.setString(4, comment);
            ps.executeUpdate();
        }
    }

    /** 最近审核记录（含学生/流水信息），供管理端查看审核历史 */
    public List<Row> recent(int limit) throws SQLException {
        List<Row> list = new ArrayList<>();
        String sql = "SELECT l.id, l.record_id, l.action, l.comment, l.audit_time, "
                   + "r.student_no, r.score, r.category_code "
                   + "FROM audit_log l JOIN score_record r ON l.record_id = r.id "
                   + "ORDER BY l.id DESC LIMIT ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Row row = new Row();
                    row.id = rs.getLong("id");
                    row.recordId = rs.getLong("record_id");
                    row.studentNo = rs.getString("student_no");
                    row.categoryCode = rs.getString("category_code");
                    row.score = rs.getBigDecimal("score");
                    row.action = rs.getString("action");
                    row.comment = rs.getString("comment");
                    row.time = rs.getTimestamp("audit_time");
                    list.add(row);
                }
            }
        }
        return list;
    }

    public static class Row {
        public long id, recordId;
        public String studentNo, categoryCode, action, comment;
        public java.math.BigDecimal score;
        public java.sql.Timestamp time;
    }
}
