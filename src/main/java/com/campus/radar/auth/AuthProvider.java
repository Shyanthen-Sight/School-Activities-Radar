package com.campus.radar.auth;

/** 认证提供者接口 */
public interface AuthProvider {
    AuthResult authenticate(String username, String password, int choice);
}
