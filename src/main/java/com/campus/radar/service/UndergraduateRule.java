package com.campus.radar.service;

import java.math.BigDecimal;

// 本科：德育≥40，智育/体育/美育/劳育各≥20，合计≥200
public class UndergraduateRule implements ScoreRule {
    @Override
    public ScoreResult judge(ScoreSummary s) {
        ScoreResult r = new ScoreResult();
        r.setTotal(s.total());
        boolean pass = true;

        if (s.getDe().compareTo(new BigDecimal("40")) < 0) {
            r.addGap("德育", new BigDecimal("40").subtract(s.getDe())); pass = false;
        }
        String[] four = {"INT", "PE", "AE", "LE"};
        BigDecimal[] vals = {s.getInt_(), s.getPe(), s.getAe(), s.getLe()};
        String[] names = {"智育", "体育", "美育", "劳育"};
        for (int i = 0; i < four.length; i++) {
            BigDecimal need = new BigDecimal("20");
            if (vals[i].compareTo(need) < 0) {
                r.addGap(names[i], need.subtract(vals[i])); pass = false;
            }
        }
        if (s.total().compareTo(new BigDecimal("200")) < 0) {
            r.addGap("合计", new BigDecimal("200").subtract(s.total())); pass = false;
        }
        r.setPassed(pass);
        return r;
    }
}
