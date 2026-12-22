package com.campus.radar.auth;

import com.campus.radar.dao.UserDao;
import com.campus.radar.entity.User;
import org.springframework.security.crypto.bcrypt.BCrypt;

/**
 * 数据库认证实现（飞书 13 章修正：读 user 表 + BCrypt 校验，不再用配置文件明文）。
 */
public class DbAuth implements AuthProvider {
    private final UserDao userDao;

    public DbAuth() { this(new UserDao()); }
    public DbAuth(UserDao userDao) { this.userDao = userDao; }

    @Override
    public AuthResult authenticate(String username, String password, int choice) {
        try {
            User u = userDao.findByUsername(username);
            if (u == null || u.getStatus() != 1) return AuthResult.failed();
            Role role = Role.of(u.getRole());
            if (role == null || !role.matchChoice(choice)) return AuthResult.failed();
            if (!BCrypt.checkpw(password, u.getPasswordHash())) return AuthResult.failed();
            return AuthResult.success(role, u.getDbAccount());
        } catch (Exception e) {
            return AuthResult.failed();
        }
    }
}
