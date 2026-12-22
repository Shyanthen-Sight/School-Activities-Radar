package com.campus.radar.dao;

import com.campus.radar.util.DbUtil;
import com.campus.radar.model.StudentProfile;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentProfileDao {
    public int countAll() throws SQLException {
        Connection c = DbUtil.getConnection();
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM student_profile");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<StudentProfile> listAll() throws SQLException {
        String sql = "SELECT * FROM student_profile ORDER BY student_no LIMIT 3";
        List<StudentProfile> list = new ArrayList<>();
        Connection c = DbUtil.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                StudentProfile s = new StudentProfile();
                s.setStudentNo(rs.getString("student_no"));
                s.setName(rs.getString("name"));
                s.setStudentType(rs.getString("student_type"));
                s.setDeScore(rs.getBigDecimal("de_score"));
                list.add(s);
            }
        }
        return list;
    }
}
