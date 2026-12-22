package com.campus.radar.service;

import com.campus.radar.dao.AuditLogDao;
import com.campus.radar.dao.ParticipationDao;
import com.campus.radar.dao.ScoreRecordDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.util.DbUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 积分服务（F06 参与入账 + F07 达标判定）。
 * 飞书二轮纠错：F06 先生成 participation + score_record(status=0)，审核通过(1)才计入达标。
 */
public class ScoreService {
    private final ScoreRecordDao recordDao = new ScoreRecordDao();
    private final ParticipationDao participationDao = new ParticipationDao();
    private final AuditLogDao auditLogDao = new AuditLogDao();
    private final StudentProfileDao profileDao = new StudentProfileDao();

    /** F06 第 1 步：报名参与 + 生成待审核流水（status=0），返回流水 id */
    public long apply(long activityId, String studentNo, String categoryCode,
                      BigDecimal score, String reason) throws SQLException {
        DbUtil.setAccount("radar_admin");
        participationDao.insert(activityId, studentNo, score);
        return recordDao.insertPending(studentNo, categoryCode, activityId, score, reason);
    }

    /** F06 第 2 步：审核（1 通过 / 2 驳回），写 audit_log；仅通过计入达标 */
    public boolean audit(long recordId, int status, long adminId, String comment) throws SQLException {
        DbUtil.setAccount("radar_admin");
        Connection c = DbUtil.getConnection();
        boolean oldAuto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            boolean ok = recordDao.updateStatus(recordId, status);
            if (ok) auditLogDao.insert(recordId, adminId, status == 1 ? "通过" : "驳回", comment);
            c.commit();
            return ok;
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(oldAuto);
        }
    }

    /** F07：按学号汇总六类通过分(status=1)并判定达标 */
    public ScoreResult judge(String studentNo) throws SQLException {
        String studentType = findStudentType(studentNo);
        BigDecimal[] sums = recordDao.sumApprovedByStudent(studentNo);
        ScoreSummary s = new ScoreSummary();
        s.setDe(sums[0]); s.setInt_(sums[1]); s.setPe(sums[2]);
        s.setAe(sums[3]); s.setLe(sums[4]); s.setX(sums[5]);
        return ScoreRuleFactory.of(studentType).judge(s);
    }

    private String findStudentType(String studentNo) throws SQLException {
        String sql = "SELECT student_type FROM student_profile WHERE student_no = ?";
        try (PreparedStatement ps = DbUtil.getConnection().prepareStatement(sql)) {
            ps.setString(1, studentNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("student_type") : null;
            }
        }
    }
}
