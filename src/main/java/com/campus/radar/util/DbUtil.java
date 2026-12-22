package com.campus.radar.util;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库连接工具：ThreadLocal 隔离连接，setAccount 绑定账号（radar_admin / radar_reader）；
 * 未配账号专属凭据时回退到 db.user/db.password。
 */
public final class DbUtil {
    private static final ThreadLocal<Connection> HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<String> ACCOUNT = new ThreadLocal<>();
    private static final Properties CFG = new Properties();

    static {
        try (InputStream in = Files.newInputStream(Paths.get("config.properties"))) {
            CFG.load(in);
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (Exception e) {
            throw new ExceptionInInitializerError("加载 config.properties 失败：" + e.getMessage());
        }
    }

    /** 绑定当前线程的数据库账号；切换账号时先关闭旧连接，避免权限串用 */
    public static void setAccount(String account) {
        Connection c = HOLDER.get();
        if (c != null) {
            try { if (!c.isClosed()) c.close(); } catch (SQLException ignored) { }
            HOLDER.remove();
        }
        ACCOUNT.set(account);
    }

    public static String getAccount() { return ACCOUNT.get(); }

    public static Connection getConnection() throws SQLException {
        Connection c = HOLDER.get();
        if (c == null || c.isClosed()) {
            String account = ACCOUNT.get();
            String user = CFG.getProperty("db.user");
            String pwd = CFG.getProperty("db.password");
            if (account != null) {
                user = CFG.getProperty("db." + account + ".user", user);
                pwd = CFG.getProperty("db." + account + ".password", pwd);
            }
            c = DriverManager.getConnection(CFG.getProperty("db.url"), user, pwd);
            HOLDER.set(c);
        }
        return c;
    }

    public static String prop(String key) { return CFG.getProperty(key); }

    public static void close() throws SQLException {
        Connection c = HOLDER.get();
        if (c != null) { c.close(); HOLDER.remove(); }
        ACCOUNT.remove();
    }

    private DbUtil() { }
}
