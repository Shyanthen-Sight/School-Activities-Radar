package com.campus.radar.service;

// 研究生：只统计六类分布，不判定达标（飞书 11.2 / UT09 / UT13）
public class GraduateRule implements ScoreRule {
    @Override
    public ScoreResult judge(ScoreSummary s) {
        ScoreResult r = new ScoreResult();
        r.setTotal(s.total());
        r.setSummary(s);      // 仅统计六类分布
        r.setJudged(false);   // 不判定
        r.setPassed(false);   // 无达标概念
        return r;
    }
}
