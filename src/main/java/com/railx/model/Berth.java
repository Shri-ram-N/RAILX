package com.railx.model;

import com.railx.model.enums.BerthType;

public class Berth {

    private Long id;
    private Long coachId;
    private Integer berthNumber;
    private BerthType berthType;
    private boolean racEligible;
    private Integer racCapacity;

    public Berth() {
    }

    public Berth(Long id, Long coachId, Integer berthNumber, BerthType berthType,
                 boolean racEligible, Integer racCapacity) {
        this.id = id;
        this.coachId = coachId;
        this.berthNumber = berthNumber;
        this.berthType = berthType;
        this.racEligible = racEligible;
        this.racCapacity = racCapacity;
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

    public boolean isRacEligible() {
        return racEligible;
    }

    public void setRacEligible(boolean racEligible) {
        this.racEligible = racEligible;
    }

    public Integer getRacCapacity() {
        return racCapacity;
    }

    public void setRacCapacity(Integer racCapacity) {
        this.racCapacity = racCapacity;
    }
}
