package com.railx.dto;

import com.railx.model.enums.Gender;

public class PassengerDTO {
    private Long passengerProfileId;
    private String passengerName;
    private Integer passengerAge;
    private Gender passengerGender;

    public PassengerDTO() {
    }

    public PassengerDTO(Long passengerProfileId, String passengerName, Integer passengerAge, Gender passengerGender) {
        this.passengerProfileId = passengerProfileId;
        this.passengerName = passengerName;
        this.passengerAge = passengerAge;
        this.passengerGender = passengerGender;
    }

    public Long getPassengerProfileId() {
        return passengerProfileId;
    }

    public void setPassengerProfileId(Long passengerProfileId) {
        this.passengerProfileId = passengerProfileId;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public void setPassengerName(String passengerName) {
        this.passengerName = passengerName;
    }

    public Integer getPassengerAge() {
        return passengerAge;
    }

    public void setPassengerAge(Integer passengerAge) {
        this.passengerAge = passengerAge;
    }

    public Gender getPassengerGender() {
        return passengerGender;
    }

    public void setPassengerGender(Gender passengerGender) {
        this.passengerGender = passengerGender;
    }
}
