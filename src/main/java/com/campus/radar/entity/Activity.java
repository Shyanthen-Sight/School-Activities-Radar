package com.campus.radar.entity;

import java.time.LocalDateTime;

public abstract class Activity {
    private long id;
    private String title;
    private String type;
    private String source;
    private String categoryCode;
    private LocalDateTime eventTime;
    private String location;
    private String ruleDesc;
    private double estimatedScore;   // 数据库已算好的分；无原始计分参数时兜底

    public abstract double calcScore();

    public String summary() {
        return title + " [" + categoryCode + "] " + calcScore() + "分";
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
}
