package com.campus.radar.auth;

/**
 * 认证结果（飞书 10.2 二轮纠错：login 统一返回 AuthResult，不越层创建菜单）。
 * 只有成功时才带 role、dbAccount、userId、studentNo。
 * 数据隔离：用户端菜单凭 userId（订阅/提醒）与 studentNo（档案）查询自己的数据。
 */
public final class AuthResult {
    private final boolean success;
    private final Role role;
    private final String dbAccount;
    private final long userId;
    private final String studentNo;

    private AuthResult(boolean success, Role role, String dbAccount, long userId, String studentNo) {
        this.success = success;
        this.role = role;
        this.dbAccount = dbAccount;
        this.userId = userId;
        this.studentNo = studentNo;
    }

    /** 管理员登录：无对应学生学号 */
    public static AuthResult success(Role role, String dbAccount, long userId) {
        return new AuthResult(true, role, dbAccount, userId, null);
    }

    /** 学生登录：学号即用户名，携带 userId + studentNo 供数据隔离 */
    public static AuthResult success(Role role, String dbAccount, long userId, String studentNo) {
        return new AuthResult(true, role, dbAccount, userId, studentNo);
    }

    public static AuthResult failed() {
        return new AuthResult(false, null, null, 0L, null);
    }

    public boolean isSuccess() { return success; }
    public Role getRole() { return role; }
    public String getDbAccount() { return dbAccount; }
    public long getUserId() { return userId; }
    public String getStudentNo() { return studentNo; }
}
