package com.campus.radar.dao;

import java.sql.PreparedStatement;
import java.sql.SQLException;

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
}
