package com.campus.radar;

import com.campus.radar.dao.ActivityDao;
import com.campus.radar.dao.StudentProfileDao;
import com.campus.radar.db.DbUtil;
import com.campus.radar.entity.Activity;
import com.campus.radar.entity.ActivityFactory;
import com.campus.radar.entity.Competition;
import com.campus.radar.entity.Lecture;
import com.campus.radar.entity.Volunteer;
import com.campus.radar.model.StudentProfile;

import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("校园活动雷达启动");

        // ===== 第 3 步成果：连库查询学生画像 =====
        StudentProfileDao dao = new StudentProfileDao();
        System.out.println("学生数：" + dao.countAll());
        for (StudentProfile s : dao.listAll()) {
            System.out.println(s.getStudentNo() + "  " + s.getName()
                    + "  " + s.getStudentType() + "  德育" + s.getDeScore());
        }

        // ===== 第 4 步成果：继承体系与多态计分（手工造对象）=====
        System.out.println("--- 多态计分演示（手工造对象）---");
        Activity a1 = ActivityFactory.create("Lecture");
        ((Lecture) a1).setHours(2);
        Activity a2 = ActivityFactory.create("Competition");
        ((Competition) a2).setLevel("省级");
        ((Competition) a2).setAward("一等奖");
        Activity a3 = ActivityFactory.create("Volunteer");
        ((Volunteer) a3).setServiceHours(3);
        for (Activity a : new Activity[]{a1, a2, a3}) {
            System.out.println(a.summary());
        }

        // ===== 第 5 步成果：F01 采集 + F03 算分（从库读真实活动）=====
        System.out.println("--- 从数据库读取活动（F01→F03）---");
        ActivityDao activityDao = new ActivityDao();
        List<Activity> activities = activityDao.listAll();
        for (Activity a : activities) {
            System.out.println(a.getId() + "  " + a.summary()
                    + "  [来源:" + a.getSource() + "]");
        }
        System.out.println("共采集 " + activities.size() + " 条活动");

        DbUtil.close();
    }
}
