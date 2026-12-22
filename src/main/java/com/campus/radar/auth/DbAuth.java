package com.campus.radar.auth;

import com.campus.radar.dao.UserDao;
import com.campus.radar.entity.User;
import org.springframework.security.crypto.bcrypt.BCrypt;

/**
 * 数据库认证实现（飞书 13 章修正：读 user 表 + BCrypt 校验，不再用配置文件明文）。
 * 登录口径：
 *   - 管理员：choice=1，用户名 admin，密码 admin123（BCrypt 校验）；
 *   - 学生：choice=2，用户名=学号，密码=学号后 6 位（user 表存后 6 位的 BCrypt 哈希）。
 * 认证成功后携带 userId 与 studentNo，供用户端做数据隔离。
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

            if (role == Role.USER) {
                // 学生：用户名即学号，携带学号用于数据隔离（档案/流水按学号查）
                return AuthResult.success(role, u.getDbAccount(), u.getId(), u.getUsername());
            }
            // 管理员：无对应学生学号
            return AuthResult.success(role, u.getDbAccount(), u.getId());
        } catch (Exception e) {
            return AuthResult.failed();
        }
    }
}
