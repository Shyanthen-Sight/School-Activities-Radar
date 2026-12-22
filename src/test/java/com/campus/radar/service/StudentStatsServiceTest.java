package com.campus.radar.service;

import com.campus.radar.model.StudentProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StudentStatsServiceTest {

    private BigDecimal bd(String v) { return v == null ? null : new BigDecimal(v); }

    private StudentProfile student(String no, String type, String grade,
                                   String de, String intel, String pe,
                                   String ae, String le, String x) {
        StudentProfile s = new StudentProfile();
        s.setStudentNo(no);
        s.setStudentType(type);
        s.setGrade(grade);
        s.setDeScore(bd(de));
        s.setIntScore(bd(intel));
        s.setPeScore(bd(pe));
        s.setAeScore(bd(ae));
        s.setLeScore(bd(le));
        s.setxScore(bd(x));
        return s;
    }

    @Test
    void ut30_averageOnlySameGradeAndType() {
        List<StudentProfile> all = List.of(
                student("1", "本科", "2022级", "10", "20", "30", "40", "50", "60"),
                student("2", "本科", "2022级", "20", "20", "30", "40", "50", "60"),
                student("3", "本科", "2023级", "100", "100", "100", "100", "100", "100"),
                student("4", "研究生", "2022级", "100", "100", "100", "100", "100", "100")
        );

        StudentStatsService.Averages avg =
                StudentStatsService.averageByGrade(all, "本科", "2022级");

        assertEquals(2, avg.getCount());
        assertEquals(15, avg.getDe(), 1e-9);
        assertEquals(20, avg.getIntel(), 1e-9);
        assertEquals(30, avg.getPe(), 1e-9);
        assertEquals(40, avg.getAe(), 1e-9);
        assertEquals(50, avg.getLe(), 1e-9);
        assertEquals(60, avg.getX(), 1e-9);
        assertEquals(215, avg.getTotal(), 1e-9);
    }

    @Test
    void ut31_nullScoresCountAsZero() {
        StudentProfile s = student("1", "本科", "2022级", null, "10", null, null, null, null);

        StudentStatsService.Averages avg =
                StudentStatsService.averageByGrade(List.of(s), "本科", "2022级");

        assertEquals(1, avg.getCount());
        assertEquals(0, avg.getDe(), 1e-9);
        assertEquals(10, avg.getIntel(), 1e-9);
        assertEquals(10, avg.getTotal(), 1e-9);
    }

    @Test
    void ut32_emptyGroupReturnsZero() {
        StudentStatsService.Averages avg =
                StudentStatsService.averageByGrade(List.of(), "本科", "2022级");

        assertEquals(0, avg.getCount());
        assertEquals(0, avg.getDe(), 1e-9);
        assertEquals(0, avg.getTotal(), 1e-9);
    }

    @Test
    void ut33_averageByTypeStillUsesAllSameType() {
        List<StudentProfile> all = List.of(
                student("1", "本科", "2022级", "10", "20", "30", "40", "50", "60"),
                student("2", "本科", "2022级", "20", "20", "30", "40", "50", "60"),
                student("3", "本科", "2023级", "100", "100", "100", "100", "100", "100"),
                student("4", "研究生", "2022级", "100", "100", "100", "100", "100", "100")
        );

        StudentStatsService.Averages avg = StudentStatsService.averageByType(all, "本科");

        assertEquals(3, avg.getCount());
        assertEquals(130.0 / 3, avg.getDe(), 1e-9);
        assertEquals(1030.0 / 3, avg.getTotal(), 1e-9);
    }
}
