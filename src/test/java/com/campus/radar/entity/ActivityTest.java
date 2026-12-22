package com.campus.radar.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ActivityTest {

    @Test
    void lectureScoreByHours() {
        Lecture l = new Lecture();
        l.setHours(2);
        assertEquals(4.0, l.calcScore(), 0.001);
    }

    @Test
    void competitionScoreByLevelAndAward() {
        Competition c = new Competition();
        c.setLevel("省级");
        c.setAward("一等奖");
        assertEquals(8.0, c.calcScore(), 0.001);

        Competition c2 = new Competition();
        c2.setLevel("国家级");
        c2.setAward("二等奖");
        assertEquals(9.0, c2.calcScore(), 0.001);   // 12 × 0.75
    }

    @Test
    void volunteerScoreByHours() {
        Volunteer v = new Volunteer();
        v.setServiceHours(3);
        assertEquals(3.0, v.calcScore(), 0.001);
    }

    @Test
    void factoryCreatesRightType() {
        assertInstanceOf(Lecture.class, ActivityFactory.create("Lecture"));
        assertInstanceOf(Competition.class, ActivityFactory.create("Competition"));
        assertInstanceOf(Volunteer.class, ActivityFactory.create("Volunteer"));
    }
}
