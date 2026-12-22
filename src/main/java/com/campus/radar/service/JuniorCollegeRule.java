package com.campus.radar.service;

import java.math.BigDecimal;

// 专升本：德育/美育/劳育各≥20，合计≥100
public class JuniorCollegeRule implements ScoreRule {
    @Override
    public ScoreResult judge(ScoreSummary s) {
        ScoreResult r = new ScoreResult();
        r.setTotal(s.total());
        r.setSummary(s);
        r.setTotalNeed(new BigDecimal("100"));
        r.setThreshold("德育", new BigDecimal("20"));
        r.setThreshold("美育", new BigDecimal("20"));
        r.setThreshold("劳育", new BigDecimal("20"));
        boolean pass = true;

        String[] cats = {"德育", "美育", "劳育"};
        BigDecimal[] vals = {s.getDe(), s.getAe(), s.getLe()};
        BigDecimal need = new BigDecimal("20");
        for (int i = 0; i < cats.length; i++) {
            if (vals[i].compareTo(need) < 0) {
                r.addGap(cats[i], need, vals[i]); pass = false;
            }
        }
        BigDecimal totalNeed = new BigDecimal("100");
        if (s.total().compareTo(totalNeed) < 0) {
            r.addGap("合计", totalNeed, s.total()); pass = false;
        }
        r.setPassed(pass);
        return r;
    }
}
