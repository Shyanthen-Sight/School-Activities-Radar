package com.campus.radar.fetch;

import com.campus.radar.entity.Activity;
import java.util.Collections;
import java.util.List;

/**
 * 网页抓取数据源（可选增强）。
 * 默认返回空列表；接入真实校园公告页时在此实现 HTTP + 解析，不影响主链路。
 */
public class WebFetcher implements Fetcher {
    @Override public String name() { return "web"; }

    @Override
    public List<Activity> fetch() {
        // 预留：接入后可在此解析网页并填充 Activity 子类对象
        return Collections.emptyList();
    }
}
