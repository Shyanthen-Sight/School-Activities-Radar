package com.campus.radar.dao;

import com.campus.radar.util.DbUtil;
import java.sql.Connection;
import java.sql.SQLException;

/** DAO 公共基类：统一取连接入口 */
public abstract class BaseDao {
    protected Connection conn() throws SQLException {
        return DbUtil.getConnection();
    }
}
