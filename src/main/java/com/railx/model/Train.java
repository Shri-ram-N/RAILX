package com.railx.model;

import com.railx.model.enums.TrainStatus;
import com.railx.model.enums.TrainType;

public class Train {
    private Long id;
    private String trainNumber;
    private String trainName;
    private TrainType trainType;
    private TrainStatus status;

    public Train() {
    }

    public Train(Long id, String trainNumber, String trainName,TrainType trainType, TrainStatus status) {
        this.id = id;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.trainType = trainType;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainName(String trainName) {
        this.trainName = trainName;
    }

    public TrainType getTrainType() {
        return trainType;
    }

    public void setTrainType(TrainType trainType) {
        this.trainType = trainType;
    }

    public TrainStatus getStatus() {
        return status;
    }

    public void setStatus(TrainStatus status) {
        this.status = status;
    }
}
