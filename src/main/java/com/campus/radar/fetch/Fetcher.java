package com.campus.radar.fetch;

import com.campus.radar.entity.Activity;
import java.util.List;

/** 数据源采集接口（飞书第四章 Fetcher，可插拔） */
public interface Fetcher {
    /** 来源名称，用于日志与 M08 数据源切换 */
    String name();
    /** 采集活动列表 */
    List<Activity> fetch();
}
