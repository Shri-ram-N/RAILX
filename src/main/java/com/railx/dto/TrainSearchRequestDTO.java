package com.railx.dto;

import java.time.LocalDate;

import com.railx.model.enums.TravelClass;

public class TrainSearchRequestDTO {
    private final String sourceStationCode;
    private final String destinationStationCode;
    private final LocalDate journeyDate;
    private final TravelClass travelClass;

    public TrainSearchRequestDTO(String sourceStationCode, String destinationStationCode,LocalDate journeyDate, TravelClass travelClass) {
        this.sourceStationCode = sourceStationCode;
        this.destinationStationCode = destinationStationCode;
        this.journeyDate = journeyDate;
        this.travelClass = travelClass;
    }

    public String getSourceStationCode() {
        return sourceStationCode;
    }

    public String getDestinationStationCode() {
        return destinationStationCode;
    }

    public LocalDate getJourneyDate() {
        return journeyDate;
    }

    public TravelClass getTravelClass() {
        return travelClass;
    }
}
