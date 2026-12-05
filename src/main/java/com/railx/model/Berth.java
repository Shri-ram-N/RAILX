package com.railx.model;

import com.railx.model.enums.BerthType;

public class Berth {

    private Long id;
    private Long coachId;
    private Integer berthNumber;
    private BerthType berthType;

    public Berth() {
    }

    public Berth(Long id, Long coachId, Integer berthNumber, BerthType berthType) {
        this.id = id;
        this.coachId = coachId;
        this.berthNumber = berthNumber;
        this.berthType = berthType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCoachId() {
        return coachId;
    }

    public void setCoachId(Long coachId) {
        this.coachId = coachId;
    }

    public Integer getBerthNumber() {
        return berthNumber;
    }

    public void setBerthNumber(Integer berthNumber) {
        this.berthNumber = berthNumber;
    }

    public BerthType getBerthType() {
        return berthType;
    }

    public void setBerthType(BerthType berthType) {
        this.berthType = berthType;
    }
}
