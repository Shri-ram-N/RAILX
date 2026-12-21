package com.railx.dto;

import java.time.Duration;
import java.time.LocalDateTime;

public class ConnectingJourneyDTO {

    private final TrainSearchResponseDTO firstResponse;
    private final TrainSearchResponseDTO secondResponse;

    public ConnectingJourneyDTO(TrainSearchResponseDTO firstResponse, TrainSearchResponseDTO secondResponse) {
        this.firstResponse = firstResponse;
        this.secondResponse = secondResponse;
    }

    public TrainSearchResponseDTO getFirstResponse() {
        return firstResponse;
    }

    public TrainSearchResponseDTO getSecondResponse() {
        return secondResponse;
    }

    public String getTransferStationCode() {
        return firstResponse.getDestinationStationCode();
    }

    public String getTransferStationName() {
        return firstResponse.getDestinationStationName();
    }

    public Duration getTransferDuration() {
        return Duration.between(firstResponse.getArrivalDatetime(), secondResponse.getDepartureDatetime());
    }

    public Duration getTotalJourneyDuration() {
        return Duration.between(firstResponse.getDepartureDatetime(), secondResponse.getArrivalDatetime());
    }

    public LocalDateTime getDepartureDatetime() {
        return firstResponse.getDepartureDatetime();
    }

    public LocalDateTime getArrivalDatetime() {
        return secondResponse.getArrivalDatetime();
    }
}
