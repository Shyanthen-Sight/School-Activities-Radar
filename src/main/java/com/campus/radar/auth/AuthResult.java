package com.campus.radar.auth;

/**
 * 认证结果（飞书 10.2 二轮纠错：login 统一返回 AuthResult，不越层创建菜单）。
 * 只有成功时才带 role 与 dbAccount。
 */
public final class AuthResult {
    private final boolean success;
    private final Role role;
    private final String dbAccount;

    private AuthResult(boolean success, Role role, String dbAccount) {
        this.success = success;
        this.role = role;
        this.dbAccount = dbAccount;
    }

    public static AuthResult success(Role role, String dbAccount) {
        return new AuthResult(true, role, dbAccount);
    }

    public static AuthResult failed() {
        return new AuthResult(false, null, null);
    }

    public boolean isSuccess() { return success; }
    public Role getRole() { return role; }
    public String getDbAccount() { return dbAccount; }
}
