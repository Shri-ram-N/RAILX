package com.railx.model;

import java.time.LocalTime;

public class TrainStop {
    private Long id;
    private Long trainRunId;
    private Long stationId;
    private Integer stopSequence;
    private LocalTime arrivalTime;
    private LocalTime departureTime;
    private Integer dayOffset;

    public TrainStop() {
    }

    public TrainStop(Long id, Long trainRunId, Long stationId, Integer stopSequence, LocalTime arrivalTime, LocalTime departureTime, Integer dayOffset) {
        this.id = id;
        this.trainRunId = trainRunId;
        this.stationId = stationId;
        this.stopSequence = stopSequence;
        this.arrivalTime = arrivalTime;
        this.departureTime = departureTime;
        this.dayOffset = dayOffset;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTrainRunId() {
        return trainRunId;
    }

    public void setTrainRunId(Long trainRunId) {
        this.trainRunId = trainRunId;
    }

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(Long stationId) {
        this.stationId = stationId;
    }

    public Integer getStopSequence() {
        return stopSequence;
    }

    public void setStopSequence(Integer stopSequence) {
        this.stopSequence = stopSequence;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public void setArrivalTime(LocalTime arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(LocalTime departureTime) {
        this.departureTime = departureTime;
    }

    public Integer getDayOffset() {
        return dayOffset;
    }

    public void setDayOffset(Integer dayOffset) {
        this.dayOffset = dayOffset;
    }
}
