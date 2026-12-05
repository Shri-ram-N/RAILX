package com.railx.dto;

import java.util.List;

public class BookingRequestDTO {
    private Long userId;
    private Long trainRunId;
    private Long sourceStopId;
    private Long destinationStopId;
    private List<PassengerDTO> passengers;

    public BookingRequestDTO() {
    }

    public BookingRequestDTO(Long userId, Long trainRunId, Long sourceStopId, Long destinationStopId, List<PassengerDTO> passengers) {
        this.userId = userId;
        this.trainRunId = trainRunId;
        this.sourceStopId = sourceStopId;
        this.destinationStopId = destinationStopId;
        this.passengers = passengers;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getTrainRunId() {
        return trainRunId;
    }

    public void setTrainRunId(Long trainRunId) {
        this.trainRunId = trainRunId;
    }

    public Long getSourceStopId() {
        return sourceStopId;
    }

    public void setSourceStopId(Long sourceStopId) {
        this.sourceStopId = sourceStopId;
    }

    public Long getDestinationStopId() {
        return destinationStopId;
    }

    public void setDestinationStopId(Long destinationStopId) {
        this.destinationStopId = destinationStopId;
    }

    public List<PassengerDTO> getPassengers() {
        return passengers;
    }

    public void setPassengers(List<PassengerDTO> passengers) {
        this.passengers = passengers;
    }
}
