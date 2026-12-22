package com.campus.radar.entity;

/**
 * 计分规则接口（飞书 4.2 CalcRule）。
 * 各活动子类按自身规则重写 calcScore()，由父类 Activity 统一实现本接口。
 */
public interface CalcRule {
    /** 按活动自身规则计算可获积分 */
    double calcScore();
}
