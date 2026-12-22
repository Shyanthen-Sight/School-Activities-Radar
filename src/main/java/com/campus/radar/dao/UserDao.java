package com.campus.radar.dao;

import com.campus.radar.entity.User;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UserDao extends BaseDao {

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, password_hash, role, db_account, status FROM user WHERE username = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                User u = new User();
                u.setId(rs.getLong("id"));
                u.setUsername(rs.getString("username"));
                u.setPasswordHash(rs.getString("password_hash"));
                u.setRole(rs.getString("role"));
                u.setDbAccount(rs.getString("db_account"));
                u.setStatus(rs.getInt("status"));
                return u;
            }
        }
    }

    /** 分页列出用户：status 可为 null 表示全部，keyword 模糊匹配用户名（学号） */
    public List<User> listPage(String keyword, Integer status, int limit, int offset) throws SQLException {
        List<User> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT id, username, role, db_account, status FROM user WHERE 1=1");
        if (keyword != null && !keyword.trim().isEmpty()) sql.append(" AND username LIKE ?");
        if (status != null) sql.append(" AND status = ?");
        sql.append(" ORDER BY id LIMIT ? OFFSET ?");
        try (PreparedStatement ps = conn().prepareStatement(sql.toString())) {
            int i = 1;
            if (keyword != null && !keyword.trim().isEmpty()) ps.setString(i++, "%" + keyword.trim() + "%");
            if (status != null) ps.setInt(i++, status);
            ps.setInt(i++, limit);
            ps.setInt(i, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User u = new User();
                    u.setId(rs.getLong("id"));
                    u.setUsername(rs.getString("username"));
                    u.setRole(rs.getString("role"));
                    u.setDbAccount(rs.getString("db_account"));
                    u.setStatus(rs.getInt("status"));
                    list.add(u);
                }
            }
        }
        return list;
    }

    public int count(String keyword, Integer status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM user WHERE 1=1");
        if (keyword != null && !keyword.trim().isEmpty()) sql.append(" AND username LIKE ?");
        if (status != null) sql.append(" AND status = ?");
        try (PreparedStatement ps = conn().prepareStatement(sql.toString())) {
            int i = 1;
            if (keyword != null && !keyword.trim().isEmpty()) ps.setString(i++, "%" + keyword.trim() + "%");
            if (status != null) ps.setInt(i, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** 启用/停用用户，禁止停用当前管理员（由调用方保护） */
    public int setStatus(long id, int status) throws SQLException {
        String sql = "UPDATE user SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, status);
            ps.setLong(2, id);
            return ps.executeUpdate();
        }
    }

    /** 调整角色，同时同步 db_account 以匹配权限 */
    public int setRole(long id, String role, String dbAccount) throws SQLException {
        String sql = "UPDATE user SET role = ?, db_account = ? WHERE id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setString(2, dbAccount);
            ps.setLong(3, id);
            return ps.executeUpdate();
        }
    }
}
