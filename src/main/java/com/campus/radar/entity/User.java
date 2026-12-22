package com.campus.radar.entity;

/** 登录用户（对应 user 表） */
public class User {
    private long id;
    private String username;
    private String passwordHash;
    private String role;       // ADMIN / USER
    private String dbAccount;  // radar_admin / radar_reader
    private int status;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getDbAccount() { return dbAccount; }
    public void setDbAccount(String dbAccount) { this.dbAccount = dbAccount; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}
