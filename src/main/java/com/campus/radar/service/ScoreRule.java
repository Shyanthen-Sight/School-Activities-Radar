package com.campus.radar.service;

// 达标判定策略接口
public interface ScoreRule {
    ScoreResult judge(ScoreSummary s);
}



