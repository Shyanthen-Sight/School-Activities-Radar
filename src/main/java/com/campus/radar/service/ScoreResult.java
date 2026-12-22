package com.campus.radar.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// 达标判定结果：是否达标 + 各类缺口 + 六类统计
public class ScoreResult {
    private boolean passed;
    private BigDecimal total;
    private List<String> gaps = new ArrayList<>();
    private boolean judged = true;

    public void addGap(String category, BigDecimal lack) {
        gaps.add(category + " 缺 " + lack);
    }

    public boolean isPassed() { return passed; }
    public void setPassed(boolean passed) { this.passed = passed; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public List<String> getGaps() { return gaps; }
    public boolean isJudged() { return judged; }
    public void setJudged(boolean judged) { this.judged = judged; }
}
