package com.campus.radar.auth;

/** 认证提供者接口（飞书第四章 AuthProvider） */
public interface AuthProvider {
    AuthResult authenticate(String username, String password, int choice);
}
