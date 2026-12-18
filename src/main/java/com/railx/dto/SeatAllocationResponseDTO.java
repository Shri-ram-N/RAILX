package com.railx.dto;

import com.railx.model.enums.AllocationType;

public class SeatAllocationResponseDTO {

    private final String coachNumber;
    private final Integer berthNumber;
    private final AllocationType allocationType;
    private final Integer racPosition;

    public SeatAllocationResponseDTO(String coachNumber, Integer berthNumber, AllocationType allocationType, Integer racPosition) {
        this.coachNumber = coachNumber;
        this.berthNumber = berthNumber;
        this.allocationType = allocationType;
        this.racPosition = racPosition;
    }

    public String getCoachNumber() {
        return coachNumber;
    }

    public Integer getBerthNumber() {
        return berthNumber;
    }

    public AllocationType getAllocationType() {
        return allocationType;
    }

    public Integer getRacPosition() {
        return racPosition;
    }
}
