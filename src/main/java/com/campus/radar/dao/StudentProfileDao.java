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

    /** 列出全部学生画像（真实数据 1865 人，分页由视图层负责，不在 DAO 层截断） */
    public List<StudentProfile> listAll() throws SQLException {
        String sql = "SELECT * FROM student_profile ORDER BY student_no";
        List<StudentProfile> list = new ArrayList<>();
        Connection c = DbUtil.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    /** 按学号精确查询；不存在返回 null */
    public StudentProfile findByStudentNo(String studentNo) throws SQLException {
        String sql = "SELECT * FROM student_profile WHERE student_no = ?";
        Connection c = DbUtil.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, studentNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** 结果集 → 实体（补全画像全部字段） */
    private StudentProfile map(ResultSet rs) throws SQLException {
        StudentProfile s = new StudentProfile();
        s.setId(rs.getLong("id"));
        s.setStudentNo(rs.getString("student_no"));
        s.setName(rs.getString("name"));
        s.setGender(rs.getString("gender"));
        s.setMajor(rs.getString("major"));
        s.setClassName(rs.getString("class_name"));
        s.setGrade(rs.getString("grade"));
        s.setStudentType(rs.getString("student_type"));
        s.setDeScore(rs.getBigDecimal("de_score"));
        s.setIntScore(rs.getBigDecimal("int_score"));
        s.setPeScore(rs.getBigDecimal("pe_score"));
        s.setAeScore(rs.getBigDecimal("ae_score"));
        s.setLeScore(rs.getBigDecimal("le_score"));
        s.setxScore(rs.getBigDecimal("x_score"));
        return s;
    }
}
