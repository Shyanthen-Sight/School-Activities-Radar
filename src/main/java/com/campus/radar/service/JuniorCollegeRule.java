package com.campus.radar.service;

import java.math.BigDecimal;

// 专升本：德育/美育/劳育各≥20，合计≥100
public class JuniorCollegeRule implements ScoreRule {
    @Override
    public ScoreResult judge(ScoreSummary s) {
        ScoreResult r = new ScoreResult();
        r.setTotal(s.total());
        boolean pass = true;

        String[] cats = {"德育", "美育", "劳育"};
        BigDecimal[] vals = {s.getDe(), s.getAe(), s.getLe()};
        BigDecimal need = new BigDecimal("20");
        for (int i = 0; i < cats.length; i++) {
            if (vals[i].compareTo(need) < 0) {
                r.addGap(cats[i], need.subtract(vals[i])); pass = false;
            }
        }
        if (s.total().compareTo(new BigDecimal("100")) < 0) {
            r.addGap("合计", new BigDecimal("100").subtract(s.total())); pass = false;
        }
        r.setPassed(pass);
        return r;
    }
}
