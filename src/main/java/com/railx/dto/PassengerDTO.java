package com.railx.dto;

import com.railx.model.enums.Gender;

public class PassengerDTO {
    private final Long passengerProfileId;
    private final String passengerName;
    private final Integer passengerAge;
    private final Gender passengerGender;

    public PassengerDTO(Long passengerProfileId, String passengerName, Integer passengerAge,Gender passengerGender) {
        this.passengerProfileId = passengerProfileId;
        this.passengerName = passengerName;
        this.passengerAge = passengerAge;
        this.passengerGender = passengerGender;
    }

    public Long getPassengerProfileId() {
        return passengerProfileId;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public Integer getPassengerAge() {
        return passengerAge;
    }

    public Gender getPassengerGender() {
        return passengerGender;
    }
}
