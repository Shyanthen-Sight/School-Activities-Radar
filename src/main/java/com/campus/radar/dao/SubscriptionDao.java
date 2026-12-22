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

    /** 新增订阅；返回插入行数。不使用 getGeneratedKeys，避免部分 MySQL 驱动在 fat jar 下的类缺失问题。 */
    public int add(long userId, String keyword) throws SQLException {
        String sql = "INSERT INTO subscription(user_id, keyword) VALUES(?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, keyword);
            return ps.executeUpdate();
        }
    }

    /** 当前用户是否已订阅某关键词（防止重复订阅，按用户隔离） */
    public boolean exists(long userId, String keyword) throws SQLException {
        String sql = "SELECT COUNT(*) FROM subscription WHERE user_id = ? AND keyword = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, keyword);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** 删除当前用户的一条订阅；返回删除行数 */
    public int remove(long userId, String keyword) throws SQLException {
        String sql = "DELETE FROM subscription WHERE user_id = ? AND keyword = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, keyword);
            return ps.executeUpdate();
        }
    }
}
