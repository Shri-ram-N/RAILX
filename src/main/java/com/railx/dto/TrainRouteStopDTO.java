package com.railx.dto;

import java.time.LocalTime;

public class TrainRouteStopDTO {
    private final Long stopId;
    private final String stationCode;
    private final String stationName;
    private final Integer stopSequence;
    private final LocalTime arrivalTime;
    private final LocalTime departureTime;
    private final Integer dayOffset;

    public TrainRouteStopDTO(Long stopId, String stationCode, String stationName,Integer stopSequence, LocalTime arrivalTime, LocalTime departureTime,Integer dayOffset) {
        this.stopId = stopId;
        this.stationCode = stationCode;
        this.stationName = stationName;
        this.stopSequence = stopSequence;
        this.arrivalTime = arrivalTime;
        this.departureTime = departureTime;
        this.dayOffset = dayOffset;
    }

    public Long getStopId() {
        return stopId;
    }

    public String getStationCode() {
        return stationCode;
    }

    public String getStationName() {
        return stationName;
    }

    public Integer getStopSequence() {
        return stopSequence;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public Integer getDayOffset() {
        return dayOffset;
    }
}
