package com.campus.radar.service;

// 达标判定策略接口（飞书第四章 ScoreRule）
public interface ScoreRule {
    ScoreResult judge(ScoreSummary s);
}



