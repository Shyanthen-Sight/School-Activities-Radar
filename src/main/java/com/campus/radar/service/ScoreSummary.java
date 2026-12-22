package com.campus.radar.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class ScoreSummary {
    private BigDecimal de  = BigDecimal.ZERO;   // 德育
    private BigDecimal int_ = BigDecimal.ZERO;  // 智育
    private BigDecimal pe  = BigDecimal.ZERO;   // 体育
    private BigDecimal ae  = BigDecimal.ZERO;   // 美育
    private BigDecimal le  = BigDecimal.ZERO;   // 劳动教育
    private BigDecimal x   = BigDecimal.ZERO;   // X模块

    public BigDecimal total() {
        return de.add(int_).add(pe).add(ae).add(le).add(x);
    }

    public Map<String, BigDecimal> asMap() {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        m.put("DE", de); m.put("INT", int_); m.put("PE", pe);
        m.put("AE", ae); m.put("LE", le); m.put("X", x);
        return m;
    }

    public BigDecimal getDe() { return de; }
    public void setDe(BigDecimal de) { this.de = de; }
    public BigDecimal getInt_() { return int_; }
    public void setInt_(BigDecimal int_) { this.int_ = int_; }
    public BigDecimal getPe() { return pe; }
    public void setPe(BigDecimal pe) { this.pe = pe; }
    public BigDecimal getAe() { return ae; }
    public void setAe(BigDecimal ae) { this.ae = ae; }
    public BigDecimal getLe() { return le; }
    public void setLe(BigDecimal le) { this.le = le; }
    public BigDecimal getX() { return x; }
    public void setX(BigDecimal x) { this.x = x; }
}
