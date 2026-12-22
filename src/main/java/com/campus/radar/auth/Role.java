package com.campus.radar.auth;

/** 角色枚举（飞书 10.2：登录时按 choice 判别） */
public enum Role {
    ADMIN(1, "管理员", "radar_admin"),
    USER(2, "用户", "radar_reader");

    private final int choice;
    private final String label;
    private final String defaultDbAccount;

    Role(int choice, String label, String defaultDbAccount) {
        this.choice = choice;
        this.label = label;
        this.defaultDbAccount = defaultDbAccount;
    }

    public int getChoice() { return choice; }
    public String getLabel() { return label; }
    public String getDefaultDbAccount() { return defaultDbAccount; }

    /** 用户在登录页选的 1/2 是否与本角色匹配 */
    public boolean matchChoice(int c) { return this.choice == c; }

    public static Role of(String name) {
        if (name == null) return null;
        for (Role r : values()) if (r.name().equalsIgnoreCase(name)) return r;
        return null;
    }
}
