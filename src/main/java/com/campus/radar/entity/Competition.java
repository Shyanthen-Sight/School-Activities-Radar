package com.campus.radar.entity;

public class Competition extends Activity {
    private String level;    // 校级 / 省级 / 国家级
    private String award;    // 一等奖 / 二等奖 / 三等奖

    @Override
    public double calcScore() {
        // 数据库只存了结果分，没有 level/award 参数，直接兜底
        if (level == null || award == null) return getEstimatedScore();
        double base = switch (level) {
            case "国家级" -> 12.0;
            case "省级"   -> 8.0;
            case "校级"   -> 4.0;
            default       -> 2.0;
        };
        double factor = switch (award) {
            case "一等奖" -> 1.0;
            case "二等奖" -> 0.75;
            case "三等奖" -> 0.5;
            default       -> 0.25;
        };
        return base * factor;
    }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getAward() { return award; }
    public void setAward(String award) { this.award = award; }
}
