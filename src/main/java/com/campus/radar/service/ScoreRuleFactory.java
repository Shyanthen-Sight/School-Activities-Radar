package com.campus.radar.service;

// 按学生类别选策略（飞书 11.2 三套身份分流）
public class ScoreRuleFactory {
    public static ScoreRule of(String studentType) {
        if (studentType == null) return new GraduateRule();
        return switch (studentType) {
            case "本科" -> new UndergraduateRule();
            case "专升本" -> new JuniorCollegeRule();
            case "研究生" -> new GraduateRule();
            default -> new GraduateRule();   // 未知身份按只统计处理
        };
    }
}
