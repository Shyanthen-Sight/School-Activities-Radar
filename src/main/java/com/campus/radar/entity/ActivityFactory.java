package com.campus.radar.entity;

public class ActivityFactory {
    /** 根据 type 字符串创建对应子类对象 — 采集时把数据库记录转成对象 */
    public static Activity create(String type) {
        return switch (type) {
            case "Lecture"     -> new Lecture();
            case "Competition" -> new Competition();
            case "Volunteer"   -> new Volunteer();
            case "Other"       -> new OtherActivity();
            default            -> new OtherActivity();   // 自定义类型统一按手动估分处理
        };
    }
}
