package com.railx.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.railx.model.enums.TrainRunStatus;

public class TrainRun {
    private Long trainRunId;
    private Long trainId;
    private LocalDate journeyDate;
    private LocalDateTime arrivalDatetime;
    private LocalDateTime departureDatetime;
    private TrainRunStatus status;
    private Long sourceStationId;
    private Long destinationStationId;

    public TrainRun() {
    }

    public TrainRun(Long trainRunId, Long trainId, LocalDate journeyDate, LocalDateTime arrivalDatetime, LocalDateTime departureDatetime, TrainRunStatus status, Long sourceStationId, Long destinationStationId) {
        this.trainRunId = trainRunId;
        this.trainId = trainId;
        this.journeyDate = journeyDate;
        this.arrivalDatetime = arrivalDatetime;
        this.departureDatetime = departureDatetime;
        this.status = status;
        this.sourceStationId = sourceStationId;
        this.destinationStationId = destinationStationId;
    }

    public Long getTrainRunId() {
        return trainRunId;
    }

    public void setTrainRunId(Long trainRunId) {
        this.trainRunId = trainRunId;
    }

    public Long getTrainId() {
        return trainId;
    }

    public void setTrainId(Long trainId) {
        this.trainId = trainId;
    }

    public LocalDate getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(LocalDate journeyDate) {
        this.journeyDate = journeyDate;
    }

    public LocalDateTime getArrivalDatetime() {
        return arrivalDatetime;
    }

    public void setArrivalDatetime(LocalDateTime arrivalDatetime) {
        this.arrivalDatetime = arrivalDatetime;
    }

    public LocalDateTime getDepartureDatetime() {
        return departureDatetime;
    }

    public void setDepartureDatetime(LocalDateTime departureDatetime) {
        this.departureDatetime = departureDatetime;
    }

    public TrainRunStatus getStatus() {
        return status;
    }

    public void setStatus(TrainRunStatus status) {
        this.status = status;
    }

    public Long getSourceStationId() {
        return sourceStationId;
    }

    public void setSourceStationId(Long sourceStationId) {
        this.sourceStationId = sourceStationId;
    }

    public Long getDestinationStationId() {
        return destinationStationId;
    }

    public void setDestinationStationId(Long destinationStationId) {
        this.destinationStationId = destinationStationId;
    }
}
