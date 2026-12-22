package com.campus.radar.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 订阅 DAO（F04：用户订阅关键词） */
public class SubscriptionDao extends BaseDao {

    public List<String> listKeywords(long userId) throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT keyword FROM subscription WHERE user_id = ? ORDER BY id";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(rs.getString("keyword"));
            }
        }
        return list;
    }

    public long add(long userId, String keyword) throws SQLException {
        String sql = "INSERT INTO subscription(user_id, keyword) VALUES(?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, keyword);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
