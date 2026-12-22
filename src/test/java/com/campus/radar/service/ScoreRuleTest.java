package com.campus.radar.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class ScoreRuleTest {

    private ScoreSummary summary(String de, String int_, String pe,
                                 String ae, String le, String x) {
        ScoreSummary s = new ScoreSummary();
        s.setDe(new BigDecimal(de));  s.setInt_(new BigDecimal(int_));
        s.setPe(new BigDecimal(pe));  s.setAe(new BigDecimal(ae));
        s.setLe(new BigDecimal(le));  s.setX(new BigDecimal(x));
        return s;
    }

    @Test
    void ut05_undergraduateNotPassWithDeGap() {
        // 合计210，德育35 → 未达标，德育缺5
        ScoreResult r = ScoreRuleFactory.of("本科")
                .judge(summary("35", "40", "30", "30", "35", "40"));
        assertFalse(r.isPassed());
        assertTrue(r.getGaps().stream().anyMatch(g -> g.contains("德育") && g.contains("5")));
    }

    @Test
    void ut06_undergraduateBoundaryPass() {
        // 合计200，分类均达标 → 达标（边界）
        ScoreResult r = ScoreRuleFactory.of("本科")
                .judge(summary("40", "40", "40", "40", "40", "0"));
        assertTrue(r.isPassed());
    }

    @Test
    void ut07_undergraduateBoundaryFail() {
        // 合计199.8 → 未达标
        ScoreResult r = ScoreRuleFactory.of("本科")
                .judge(summary("40", "40", "40", "39.8", "40", "0"));
        assertFalse(r.isPassed());
    }

    @Test
    void ut08_juniorCollegeUsesOwnRule() {
        // 专升本：德育/美育/劳育各20，合计100 → 达标（不应误用本科规则）
        ScoreResult r = ScoreRuleFactory.of("专升本")
                .judge(summary("20", "20", "20", "20", "20", "0"));
        assertTrue(r.isPassed());
    }

    @Test
    void ut09_graduateOnlyCounts() {
        // 研究生：只统计不判定
        ScoreResult r = ScoreRuleFactory.of("研究生")
                .judge(summary("10", "10", "10", "10", "10", "0"));
        assertFalse(r.isJudged());
        assertEquals(new BigDecimal("50"), r.getTotal());
    }

    @Test
    void ut12_undergraduateAllPassNoGap() {
        // 本科六类 + 合计全达标 → 达标且无缺口
        ScoreResult r = ScoreRuleFactory.of("本科")
                .judge(summary("45", "50", "25", "25", "25", "30"));
        assertTrue(r.isPassed());
        assertTrue(r.getGaps().isEmpty());
    }

    @Test
    void ut13_graduateIdentityOnlyCounts() {
        // 研究生身份：只统计不判定（UT09 身份分流补充）
        ScoreResult r = ScoreRuleFactory.of("研究生")
                .judge(summary("50", "60", "30", "30", "40", "20"));
        assertFalse(r.isJudged());
        assertEquals(new BigDecimal("230"), r.getTotal());
    }
}
