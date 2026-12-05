package com.railx.model;

import com.railx.model.enums.TravelClass;

public class Coach {
    private Long id;
    private Long trainId;
    private String coachNumber;
    private TravelClass classType;

    public Coach() {
    }

    public Coach(Long id, Long trainId, String coachNumber, TravelClass classType) {
        this.id = id;
        this.trainId = trainId;
        this.coachNumber = coachNumber;
        this.classType = classType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTrainId() {
        return trainId;
    }

    public void setTrainId(Long trainId) {
        this.trainId = trainId;
    }

    public String getCoachNumber() {
        return coachNumber;
    }

    public void setCoachNumber(String coachNumber) {
        this.coachNumber = coachNumber;
    }

    public TravelClass getClassType() {
        return classType;
    }

    public void setClassType(TravelClass classType) {
        this.classType = classType;
    }
}
