package com.campus.radar.fetch;

import com.campus.radar.entity.Activity;
import java.util.Collections;
import java.util.List;

/**
 * 今日校园 / 智慧校园数据源（预留）。
 * 需校方授权后方可实现真实接口，当前返回空列表。
 */
public class WiseduFetcher implements Fetcher {
    @Override public String name() { return "wisedu"; }

    @Override
    public List<Activity> fetch() {
        // 预留：校方授权后在此对接今日校园活动接口
        return Collections.emptyList();
    }
}
