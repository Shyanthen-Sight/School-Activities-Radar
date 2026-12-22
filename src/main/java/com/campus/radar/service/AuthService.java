package com.campus.radar.service;

import com.campus.radar.auth.AuthProvider;
import com.campus.radar.auth.AuthResult;
import com.campus.radar.auth.DbAuth;

/** 认证服务：只返回认证结果，不越层创建菜单（飞书 10.2 二轮纠错） */
public class AuthService {
    private final AuthProvider authProvider;

    public AuthService() { this(new DbAuth()); }
    public AuthService(AuthProvider authProvider) { this.authProvider = authProvider; }

    public AuthResult login(String inputUser, String inputPwd, int choice) {
        return authProvider.authenticate(inputUser, inputPwd, choice);
    }
}
