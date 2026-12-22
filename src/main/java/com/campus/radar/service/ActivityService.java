package com.campus.radar.service;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.entity.Activity;
import com.campus.radar.fetch.Fetcher;
import com.campus.radar.fetch.MockFetcher;
import com.campus.radar.fetch.WebFetcher;
import com.campus.radar.fetch.WiseduFetcher;
import com.campus.radar.util.DbUtil;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * 活动采集服务（F01 并发采集 + F02 去重入库 + F03 算分排序）。
 * 飞书 6.1 / 二轮纠错：后台线程提交任务前显式绑定 radar_admin。
 */
public class ActivityService {
    private final ActivityDao activityDao;
    private final List<Fetcher> fetchers;

    public ActivityService() {
        this(new ActivityDao());
    }

    public ActivityService(ActivityDao activityDao) {
        this(activityDao, defaultFetchers());
    }

    public ActivityService(ActivityDao activityDao, List<Fetcher> fetchers) {
        this.activityDao = activityDao;
        this.fetchers = fetchers;
    }

    private static List<Fetcher> defaultFetchers() {
        List<Fetcher> f = new ArrayList<>();
        f.add(new MockFetcher());
        f.add(new WebFetcher());
        f.add(new WiseduFetcher());
        return f;
    }

    /** F01：线程池并发采集各数据源，异常来源跳过；返回全部采集到的活动 */
    public List<Activity> collect() {
        DbUtil.setAccount("radar_admin");   // 后台线程显式绑定写账号
        List<Activity> all = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<List<Activity>>> futures = new ArrayList<>();
        for (Fetcher f : fetchers) {
            futures.add(pool.submit(() -> {
                try { return f.fetch(); }
                catch (Exception e) { return new ArrayList<Activity>(); }
            }));
        }
        for (Future<List<Activity>> fu : futures) {
            try { all.addAll(fu.get()); }
            catch (Exception e) { /* 单个来源失败跳过，不影响其余 */ }
        }
        pool.shutdown();
        return all;
    }

    /** F02：对采集结果去重入库，返回真实新增条数 */
    public int dedupAndSave(List<Activity> list) throws SQLException {
        DbUtil.setAccount("radar_admin");
        return activityDao.dedupInsert(list);
    }

    /** F03：按积分降序、同分按截止时间升序排序 */
    public List<Activity> sortByScore(List<Activity> list) {
        List<Activity> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparingDouble(Activity::calcScore).reversed()
                .thenComparing(a -> a.getEventTime() == null ? java.time.LocalDateTime.MAX : a.getEventTime()));
        return sorted;
    }
}
