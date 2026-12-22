package com.campus.radar.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 达标判定结果：是否达标 + 各类缺口 + 六类统计
public class ScoreResult {
    /** 一条缺口明细：类别 / 达标线 / 已获得 / 还差多少 */
    public static class GapInfo {
        private final String category;
        private final BigDecimal need;
        private final BigDecimal got;
        private final BigDecimal lack;

        public GapInfo(String category, BigDecimal need, BigDecimal got) {
            this.category = category;
            this.need = need;
            this.got = got;
            this.lack = need.subtract(got);
        }
        public String getCategory() { return category; }
        public BigDecimal getNeed() { return need; }
        public BigDecimal getGot() { return got; }
        public BigDecimal getLack() { return lack; }
    }

    private boolean passed;
    private BigDecimal total;
    private final List<String> gaps = new ArrayList<>();       // 兼容旧调用：如"德育 缺 5"
    private final List<GapInfo> gapInfos = new ArrayList<>();  // 结构化明细：达标线/已获得/缺口
    private boolean judged = true;
    // 六类实得分 + 各类达标线（供档案页展示"达标线/已获得"）
    private ScoreSummary summary;
    private final Map<String, BigDecimal> thresholds = new LinkedHashMap<>();
    private BigDecimal totalNeed = BigDecimal.ZERO;

    /** 旧接口：只有缺口值，没有门槛/实得（保留兼容） */
    public void addGap(String category, BigDecimal lack) {
        gaps.add(category + " 缺 " + lack);
        gapInfos.add(new GapInfo(category, lack, BigDecimal.ZERO));
    }

    /** 新接口：达标线 + 已获得，自动算缺口 */
    public void addGap(String category, BigDecimal need, BigDecimal got) {
        GapInfo info = new GapInfo(category, need, got);
        gapInfos.add(info);
        gaps.add(category + " 缺 " + info.getLack()); // 保持 getGaps() 兼容
    }

    public boolean isPassed() { return passed; }
    public void setPassed(boolean passed) { this.passed = passed; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public List<String> getGaps() { return gaps; }
    public List<GapInfo> getGapInfos() { return gapInfos; }
    public boolean isJudged() { return judged; }
    public void setJudged(boolean judged) { this.judged = judged; }
    public ScoreSummary getSummary() { return summary; }
    public void setSummary(ScoreSummary summary) { this.summary = summary; }
    public Map<String, BigDecimal> getThresholds() { return thresholds; }
    public void setThreshold(String category, BigDecimal need) { thresholds.put(category, need); }
    public BigDecimal getTotalNeed() { return totalNeed; }
    public void setTotalNeed(BigDecimal totalNeed) { this.totalNeed = totalNeed; }
}
