package com.campus.radar.service;

import java.math.BigDecimal;

// 本科：德育≥40，智育/体育/美育/劳育各≥20，合计≥200
public class UndergraduateRule implements ScoreRule {
    @Override
    public ScoreResult judge(ScoreSummary s) {
        ScoreResult r = new ScoreResult();
        r.setTotal(s.total());
        r.setSummary(s);
        r.setTotalNeed(new BigDecimal("200"));
        r.setThreshold("德育", new BigDecimal("40"));
        r.setThreshold("智育", new BigDecimal("20"));
        r.setThreshold("体育", new BigDecimal("20"));
        r.setThreshold("美育", new BigDecimal("20"));
        r.setThreshold("劳育", new BigDecimal("20"));
        boolean pass = true;

        BigDecimal deNeed = new BigDecimal("40");
        if (s.getDe().compareTo(deNeed) < 0) {
            r.addGap("德育", deNeed, s.getDe()); pass = false;
        }
        String[] four = {"INT", "PE", "AE", "LE"};
        BigDecimal[] vals = {s.getInt_(), s.getPe(), s.getAe(), s.getLe()};
        String[] names = {"智育", "体育", "美育", "劳育"};
        for (int i = 0; i < four.length; i++) {
            BigDecimal need = new BigDecimal("20");
            if (vals[i].compareTo(need) < 0) {
                r.addGap(names[i], need, vals[i]); pass = false;
            }
        }
        BigDecimal totalNeed = new BigDecimal("200");
        if (s.total().compareTo(totalNeed) < 0) {
            r.addGap("合计", totalNeed, s.total()); pass = false;
        }
        r.setPassed(pass);
        return r;
    }
}
