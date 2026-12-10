package com.railx.dto;

import java.util.List;

import com.railx.model.enums.TravelClass;

public class BookingRequestDTO {
    private final Long trainRunId;
    private final Long sourceStopId;
    private final Long destinationStopId;
    private final TravelClass travelClass;
    private final List<PassengerDTO> passengers;

    public BookingRequestDTO(Long trainRunId, Long sourceStopId, Long destinationStopId,TravelClass travelClass, List<PassengerDTO> passengers) {
        this.trainRunId = trainRunId;
        this.sourceStopId = sourceStopId;
        this.destinationStopId = destinationStopId;
        this.travelClass = travelClass;
        this.passengers = List.copyOf(passengers);
    }

    public Long getTrainRunId() {
        return trainRunId;
    }

    public Long getSourceStopId() {
        return sourceStopId;
    }

    public Long getDestinationStopId() {
        return destinationStopId;
    }

    public TravelClass getTravelClass() {
        return travelClass;
    }

    public List<PassengerDTO> getPassengers() {
        return passengers;
    }
}
