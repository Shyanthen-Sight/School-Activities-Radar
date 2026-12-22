package com.campus.radar.entity;

import java.time.LocalDateTime;

public abstract class Activity implements CalcRule {
    private long id;
    private String title;
    private String type;
    private String source;
    private String categoryCode;
    private LocalDateTime eventTime;
    private String location;
    private String ruleDesc;
    private double estimatedScore;   // 数据库已算好的分；无原始计分参数时兜底
    private int status;              // 0 待发布 / 1 已发布 / 2 已结束

    public abstract double calcScore();

    public String summary() {
        return title + " [" + getCategoryName() + "] " + calcScore() + "分";
    }

    /** 类别中文名：DE=德育 INT=智育 PE=体育 AE=美育 LE=劳动教育 X=X模块；未知原样返回 */
    public String getCategoryName() { return categoryNameOf(categoryCode); }

    /** 静态类别中文名，供 DAO / 视图复用 */
    public static String categoryNameOf(String code) {
        if (code == null) return "";
        switch (code.trim().toUpperCase()) {
            case "DE":  return "德育";
            case "INT": return "智育";
            case "PE":  return "体育";
            case "AE":  return "美育";
            case "LE":  return "劳动教育";
            case "X":   return "X模块";
            default:    return code;
        }
    }

    /** 活动类型中文名：Lecture=讲座 Competition=竞赛 Volunteer=志愿服务；未知原样返回 */
    public String getTypeName() {
        if (type == null) return "";
        switch (type.trim().toLowerCase()) {
            case "lecture":     return "讲座";
            case "competition": return "竞赛";
            case "volunteer":   return "志愿服务";
            case "other":       return "其他活动";
            default:            return type;
        }
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }
    public LocalDateTime getEventTime() { return eventTime; }
    public void setEventTime(LocalDateTime eventTime) { this.eventTime = eventTime; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getRuleDesc() { return ruleDesc; }
    public void setRuleDesc(String ruleDesc) { this.ruleDesc = ruleDesc; }
    public double getEstimatedScore() { return estimatedScore; }
    public void setEstimatedScore(double estimatedScore) { this.estimatedScore = estimatedScore; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}
