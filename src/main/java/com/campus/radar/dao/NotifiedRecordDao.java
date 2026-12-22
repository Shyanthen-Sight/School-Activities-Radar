package com.campus.radar.dao;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** 已提醒记录 DAO（F05：按天去重，唯一键 activity_id+user_id+notify_date） */
public class NotifiedRecordDao extends BaseDao {

    /** 同一活动同一用户当天是否已提醒过 */
    public boolean existsToday(long activityId, long userId, LocalDate date) throws SQLException {
        String sql = "SELECT 1 FROM notified_record WHERE activity_id = ? AND user_id = ? AND notify_date = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, activityId);
            ps.setLong(2, userId);
            ps.setDate(3, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** 记录一次提醒；IGNORE 应对并发下的唯一键冲突 */
    public void record(long activityId, long userId, LocalDate date) throws SQLException {
        String sql = "INSERT IGNORE INTO notified_record(activity_id, user_id, notify_time, notify_date) "
                   + "VALUES(?,?,NOW(),?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, activityId);
            ps.setLong(2, userId);
            ps.setDate(3, Date.valueOf(date));
            ps.executeUpdate();
        }
    }
}
