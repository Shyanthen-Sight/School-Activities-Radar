package com.campus.radar.fetch;

import com.campus.radar.entity.Activity;
import com.campus.radar.entity.ActivityFactory;
import com.campus.radar.entity.Competition;
import com.campus.radar.entity.Lecture;
import com.campus.radar.entity.Volunteer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 内置模拟数据源（默认启用，无需联网） */
public class MockFetcher implements Fetcher {
    @Override public String name() { return "mock"; }

    @Override
    public List<Activity> fetch() {
        List<Activity> list = new ArrayList<>();

        Lecture lec = (Lecture) ActivityFactory.create("Lecture");
        lec.setTitle("人工智能伦理专题讲座");
        lec.setType("Lecture");
        lec.setCategoryCode("INT");
        lec.setSource(name());
        lec.setLocation("图书馆报告厅");
        lec.setHours(2);
        lec.setEventTime(LocalDateTime.of(2026, 12, 27, 14, 0));
        list.add(lec);

        Competition comp = (Competition) ActivityFactory.create("Competition");
        comp.setTitle("校级数学建模竞赛");
        comp.setType("Competition");
        comp.setCategoryCode("INT");
        comp.setSource(name());
        comp.setLevel("省级");
        comp.setAward("二等奖");
        comp.setEventTime(LocalDateTime.of(2027, 1, 15, 9, 0));
        list.add(comp);

        Volunteer vol = (Volunteer) ActivityFactory.create("Volunteer");
        vol.setTitle("校园环保志愿服务");
        vol.setType("Volunteer");
        vol.setCategoryCode("LE");
        vol.setSource(name());
        vol.setServiceHours(4);
        vol.setEventTime(LocalDateTime.of(2026, 12, 29, 8, 30));
        list.add(vol);

        return list;
    }
}
