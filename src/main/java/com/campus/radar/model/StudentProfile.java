package com.campus.radar.model;

import java.math.BigDecimal;

public class StudentProfile {
    private long id;
    private String studentNo;
    private String name;
    private String gender;
    private String major;
    private String className;
    private String grade;
    private String studentType;
    private BigDecimal deScore, intScore, peScore, aeScore, leScore, xScore;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getStudentType() {
        return studentType;
    }

    public void setStudentType(String studentType) {
        this.studentType = studentType;
    }

    public BigDecimal getDeScore() {
        return deScore;
    }

    public void setDeScore(BigDecimal deScore) {
        this.deScore = deScore;
    }

    public BigDecimal getIntScore() {
        return intScore;
    }

    public void setIntScore(BigDecimal intScore) {
        this.intScore = intScore;
    }

    public BigDecimal getPeScore() {
        return peScore;
    }

    public void setPeScore(BigDecimal peScore) {
        this.peScore = peScore;
    }

    public BigDecimal getAeScore() {
        return aeScore;
    }

    public void setAeScore(BigDecimal aeScore) {
        this.aeScore = aeScore;
    }

    public BigDecimal getLeScore() {
        return leScore;
    }

    public void setLeScore(BigDecimal leScore) {
        this.leScore = leScore;
    }

    public BigDecimal getxScore() {
        return xScore;
    }

    public void setxScore(BigDecimal xScore) {
        this.xScore = xScore;
    }
}

