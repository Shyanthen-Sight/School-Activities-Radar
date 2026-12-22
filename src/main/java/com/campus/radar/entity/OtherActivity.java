package com.campus.radar.entity;

/** 其他活动：类型不固定，积分由管理员手动录入，calcScore 直接返回预估分 */
public class OtherActivity extends Activity {
    @Override
    public double calcScore() {
        return getEstimatedScore();
    }
}
