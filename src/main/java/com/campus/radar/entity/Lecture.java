package com.campus.radar.entity;

public class Lecture extends Activity {
    private double hours;          // 讲座时长（小时），从库读出时为 0
    private static final double PER_HOUR = 2.0;   // 2 积分/小时

    @Override
    public double calcScore() {
        // 有原始参数按规则算；没有则用数据库已算好的预估分兜底
        return hours > 0 ? hours * PER_HOUR : getEstimatedScore();
    }

    public double getHours() { return hours; }
    public void setHours(double hours) { this.hours = hours; }
}
