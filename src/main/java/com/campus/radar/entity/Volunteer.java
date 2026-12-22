package com.campus.radar.entity;

public class Volunteer extends Activity {
    private double serviceHours;   // 服务小时数
    private static final double PER_HOUR = 1.0;   // 1 积分/小时

    @Override
    public double calcScore() {
        return serviceHours > 0 ? serviceHours * PER_HOUR : getEstimatedScore();
    }

    public double getServiceHours() { return serviceHours; }
    public void setServiceHours(double serviceHours) { this.serviceHours = serviceHours; }
}
