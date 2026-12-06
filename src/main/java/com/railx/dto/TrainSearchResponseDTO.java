package com.railx.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.railx.model.enums.TrainRunStatus;
import com.railx.model.enums.TrainType;

public class TrainSearchResponseDTO {
    private Long trainRunId;
    private String trainNumber;
    private String trainName;
    private TrainType trainType;
    private LocalDate journeyDate;
    private String sourceStationCode;
    private String sourceStationName;
    private String destinationStationCode;
    private String destinationStationName;
    private LocalDateTime departureDatetime;
    private LocalDateTime arrivalDatetime;
    private TrainRunStatus status;

    public TrainSearchResponseDTO() {
    }

    public TrainSearchResponseDTO(Long trainRunId, String trainNumber, String trainName,TrainType trainType, LocalDate journeyDate, String sourceStationCode,String sourceStationName, String destinationStationCode,String destinationStationName, LocalDateTime departureDatetime,LocalDateTime arrivalDatetime, TrainRunStatus status) {
        this.trainRunId = trainRunId;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.trainType = trainType;
        this.journeyDate = journeyDate;
        this.sourceStationCode = sourceStationCode;
        this.sourceStationName = sourceStationName;
        this.destinationStationCode = destinationStationCode;
        this.destinationStationName = destinationStationName;
        this.departureDatetime = departureDatetime;
        this.arrivalDatetime = arrivalDatetime;
        this.status = status;
    }

    public Long getTrainRunId() {
        return trainRunId;
    }

    public void setTrainRunId(Long trainRunId) {
        this.trainRunId = trainRunId;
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

    public LocalDate getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(LocalDate journeyDate) {
        this.journeyDate = journeyDate;
    }

    public String getSourceStationCode() {
        return sourceStationCode;
    }

    public void setSourceStationCode(String sourceStationCode) {
        this.sourceStationCode = sourceStationCode;
    }

    public String getSourceStationName() {
        return sourceStationName;
    }

    public void setSourceStationName(String sourceStationName) {
        this.sourceStationName = sourceStationName;
    }

    public String getDestinationStationCode() {
        return destinationStationCode;
    }

    public void setDestinationStationCode(String destinationStationCode) {
        this.destinationStationCode = destinationStationCode;
    }

    public String getDestinationStationName() {
        return destinationStationName;
    }

    public void setDestinationStationName(String destinationStationName) {
        this.destinationStationName = destinationStationName;
    }

    public LocalDateTime getDepartureDatetime() {
        return departureDatetime;
    }

    public void setDepartureDatetime(LocalDateTime departureDatetime) {
        this.departureDatetime = departureDatetime;
    }

    public LocalDateTime getArrivalDatetime() {
        return arrivalDatetime;
    }

    public void setArrivalDatetime(LocalDateTime arrivalDatetime) {
        this.arrivalDatetime = arrivalDatetime;
    }

    public TrainRunStatus getStatus() {
        return status;
    }

    public void setStatus(TrainRunStatus status) {
        this.status = status;
    }
}
