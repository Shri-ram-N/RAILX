package com.railx.dto;

import java.time.LocalDate;

import com.railx.model.enums.TravelClass;

public class TrainSearchRequestDTO {
    private String sourceStationCode;
    private String destinationStationCode;
    private LocalDate journeyDate;
    private TravelClass travelClass;

    public TrainSearchRequestDTO() {
    }

    public TrainSearchRequestDTO(String sourceStationCode, String destinationStationCode, LocalDate journeyDate, TravelClass travelClass) {
        this.sourceStationCode = sourceStationCode;
        this.destinationStationCode = destinationStationCode;
        this.journeyDate = journeyDate;
        this.travelClass = travelClass;
    }

    public String getSourceStationCode() {
        return sourceStationCode;
    }

    public void setSourceStationCode(String sourceStationCode) {
        this.sourceStationCode = sourceStationCode;
    }

    public String getDestinationStationCode() {
        return destinationStationCode;
    }

    public void setDestinationStationCode(String destinationStationCode) {
        this.destinationStationCode = destinationStationCode;
    }

    public LocalDate getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(LocalDate journeyDate) {
        this.journeyDate = journeyDate;
    }

    public TravelClass getTravelClass() {
        return travelClass;
    }

    public void setTravelClass(TravelClass travelClass) {
        this.travelClass = travelClass;
    }
}
