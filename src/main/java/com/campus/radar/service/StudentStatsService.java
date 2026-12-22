package com.campus.radar.service;

import com.campus.radar.model.StudentProfile;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学生画像统计服务。
 * 统一按 student_profile 画像快照口径计算六类均分与合计均分，
 * 供管理端图表与用户端个人对比图复用，保证两端平均分口径一致。
 */
public final class StudentStatsService {
    private StudentStatsService() {}

    /** 按身份计算平均值；studentType 为 null 时统计全部学生 */
    public static Averages averageByType(List<StudentProfile> all, String studentType) {
        return averages(all.stream()
                .filter(s -> studentType == null || studentType.equals(s.getStudentType()))
                .toList());
    }

    /** 按年级 + 身份计算平均值；任一条件为 null 时忽略该条件 */
    public static Averages averageByGrade(List<StudentProfile> all, String studentType, String grade) {
        return averages(all.stream()
                .filter(s -> studentType == null || studentType.equals(s.getStudentType()))
                .filter(s -> grade == null || grade.equals(s.getGrade()))
                .toList());
    }

    /** 对给定学生集合计算六类均分与合计均分 */
    private static Averages averages(List<StudentProfile> group) {
        double[] sums = new double[6];
        for (StudentProfile s : group) {
            sums[0] += nvl(s.getDeScore()).doubleValue();
            sums[1] += nvl(s.getIntScore()).doubleValue();
            sums[2] += nvl(s.getPeScore()).doubleValue();
            sums[3] += nvl(s.getAeScore()).doubleValue();
            sums[4] += nvl(s.getLeScore()).doubleValue();
            sums[5] += nvl(s.getxScore()).doubleValue();
        }

        int n = group.size();
        double[] avg = new double[6];
        for (int i = 0; i < 6; i++) avg[i] = n == 0 ? 0 : sums[i] / n;
        double total = 0;
        for (double v : avg) total += v;

        return new Averages(n, avg[0], avg[1], avg[2], avg[3], avg[4], avg[5], total);
    }

    /** 取某学生的六类画像分（顺序：德育/智育/体育/美育/劳育/X模块） */
    public static double[] sixOf(StudentProfile s) {
        double[] v = new double[6];
        if (s == null) return v;
        v[0] = nvl(s.getDeScore()).doubleValue();
        v[1] = nvl(s.getIntScore()).doubleValue();
        v[2] = nvl(s.getPeScore()).doubleValue();
        v[3] = nvl(s.getAeScore()).doubleValue();
        v[4] = nvl(s.getLeScore()).doubleValue();
        v[5] = nvl(s.getxScore()).doubleValue();
        return v;
    }

    /** 取某学生的六类画像合计分 */
    public static double totalOf(StudentProfile s) {
        double total = 0;
        for (double v : sixOf(s)) total += v;
        return total;
    }

    private static BigDecimal nvl(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    /** 统计结果：人数 + 六类均分 + 合计均分 */
    public static final class Averages {
        private final int count;
        private final double[] six = new double[6];
        private final double total;

        private Averages(int count, double de, double intel, double pe, double ae,
                         double le, double x, double total) {
            this.count = count;
            this.six[0] = de;
            this.six[1] = intel;
            this.six[2] = pe;
            this.six[3] = ae;
            this.six[4] = le;
            this.six[5] = x;
            this.total = total;
        }

        public int getCount() { return count; }
        public double getDe() { return six[0]; }
        public double getIntel() { return six[1]; }
        public double getPe() { return six[2]; }
        public double getAe() { return six[3]; }
        public double getLe() { return six[4]; }
        public double getX() { return six[5]; }
        public double[] getSix() { return six.clone(); }
        public double getTotal() { return total; }
    }
}
