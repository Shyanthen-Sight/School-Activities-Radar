package com.campus.radar.service;

import com.campus.radar.auth.AuthResult;
import com.campus.radar.auth.DbAuth;
import com.campus.radar.auth.Role;
import com.campus.radar.util.DbUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 认证与数据隔离测试：学号+后6位登录、管理员登录、错误密码拒绝、登录态携带 studentNo/userId */
class AuthServiceTest {
    private final AuthService authService = new AuthService(new DbAuth());

    @BeforeEach
    void setup() { DbUtil.setAccount("radar_admin"); }

    @Test
    void studentLoginByStudentNoAndLastSix() {
        // 夏飞 232154101137，密码为后 6 位 101137
        AuthResult r = authService.login("232154101137", "101137", 2);
        assertTrue(r.isSuccess());
        assertEquals(Role.USER, r.getRole());
        assertEquals("232154101137", r.getStudentNo());
        assertEquals(361L, r.getUserId());
        assertEquals("radar_reader", r.getDbAccount());
    }

    @Test
    void studentLoginWrongPasswordFails() {
        AuthResult r = authService.login("232154101137", "000000", 2);
        assertFalse(r.isSuccess());
    }

    @Test
    void studentLoginWrongChoiceFails() {
        // 学生账号选管理员身份应失败
        AuthResult r = authService.login("232154101137", "101137", 1);
        assertFalse(r.isSuccess());
    }

    @Test
    void nonexistentStudentFails() {
        AuthResult r = authService.login("999999999999", "999999", 2);
        assertFalse(r.isSuccess());
    }

    @Test
    void adminLoginStillWorks() {
        AuthResult r = authService.login("admin", "admin123", 1);
        assertTrue(r.isSuccess());
        assertEquals(Role.ADMIN, r.getRole());
        assertEquals(1L, r.getUserId());
        assertNull(r.getStudentNo());
    }

    @Test
    void anotherStudentIsolatedByIdentity() {
        // 庄严 201906621123，密码后6位 621123，user_id=2
        AuthResult r = authService.login("201906621123", "621123", 2);
        assertTrue(r.isSuccess());
        assertEquals("201906621123", r.getStudentNo());
        assertEquals(2L, r.getUserId());
        // 与夏飞(user_id=361)不同 → 订阅/提醒按 userId 隔离生效
        assertNotEquals(361L, r.getUserId());
    }
}
