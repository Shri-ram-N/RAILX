package com.railx.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.railx.model.enums.TrainRunStatus;
import com.railx.model.enums.TrainType;

public class TrainSearchResponseDTO {
    private final Long trainRunId;
    private final String trainNumber;
    private final String trainName;
    private final TrainType trainType;
    private final LocalDate journeyDate;
    private final String sourceStationCode;
    private final String sourceStationName;
    private final String destinationStationCode;
    private final String destinationStationName;
    private final LocalDateTime departureDatetime;
    private final LocalDateTime arrivalDatetime;
    private final TrainRunStatus status;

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

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public TrainType getTrainType() {
        return trainType;
    }

    public LocalDate getJourneyDate() {
        return journeyDate;
    }

    public String getSourceStationCode() {
        return sourceStationCode;
    }

    public String getSourceStationName() {
        return sourceStationName;
    }

    public String getDestinationStationCode() {
        return destinationStationCode;
    }

    public String getDestinationStationName() {
        return destinationStationName;
    }

    public LocalDateTime getDepartureDatetime() {
        return departureDatetime;
    }

    public LocalDateTime getArrivalDatetime() {
        return arrivalDatetime;
    }

    public TrainRunStatus getStatus() {
        return status;
    }
}
