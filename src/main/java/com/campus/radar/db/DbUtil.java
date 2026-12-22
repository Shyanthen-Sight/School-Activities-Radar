package com.campus.radar.db;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.*;
import java.util.Properties;

public final class DbUtil {
    private static final ThreadLocal<Connection> HOLDER = new ThreadLocal<>();
    private static final Properties CFG = new Properties();

    static {
        try (InputStream in = Files.newInputStream(Paths.get("config.properties"))) {
            CFG.load(in);
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (Exception e) {
            throw new ExceptionInInitializerError("加载 config.properties 失败：" + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        Connection c = HOLDER.get();
        if (c == null || c.isClosed()) {
            String url = CFG.getProperty("db.url");
            String user = CFG.getProperty("db.user");
            String pwd = CFG.getProperty("db.password");
            c = DriverManager.getConnection(url, user, pwd);
            HOLDER.set(c);
        }
        return c;
    }

    public static void close() throws SQLException {
        Connection c = HOLDER.get();
        if (c != null) { c.close(); HOLDER.remove(); }
    }

    private DbUtil() {}
}
