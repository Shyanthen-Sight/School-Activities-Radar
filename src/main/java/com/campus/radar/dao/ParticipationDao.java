package com.campus.radar.dao;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 参与记录 DAO（F06：报名参与活动） */
public class ParticipationDao extends BaseDao {

    public long insert(long activityId, String studentNo, BigDecimal earnedScore) throws SQLException {
        String sql = "INSERT INTO participation(activity_id, student_no, earned_score) VALUES(?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, activityId);
            ps.setString(2, studentNo);
            ps.setBigDecimal(3, earnedScore);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
