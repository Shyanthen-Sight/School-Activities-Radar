package com.campus.radar.dao;

import com.campus.radar.entity.User;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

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
}
