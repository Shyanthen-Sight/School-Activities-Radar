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

    /** 管理端 M02：跨用户列出订阅，带学号（用户名） */
    public List<Row> listAllWithUser() throws SQLException {
        List<Row> list = new ArrayList<>();
        String sql = "SELECT s.id, s.user_id, s.keyword, s.create_time, u.username "
                   + "FROM subscription s JOIN user u ON s.user_id = u.id ORDER BY s.id";
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Row row = new Row();
                row.id = rs.getLong("id");
                row.userId = rs.getLong("user_id");
                row.username = rs.getString("username");
                row.keyword = rs.getString("keyword");
                row.time = rs.getTimestamp("create_time");
                list.add(row);
            }
        }
        return list;
    }

    /** 管理端按订阅 id 删除 */
    public int deleteById(long id) throws SQLException {
        String sql = "DELETE FROM subscription WHERE id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate();
        }
    }

    public static class Row {
        public long id, userId;
        public String username, keyword;
        public java.sql.Timestamp time;
    }
}
