package com.railx.model;

import java.time.LocalDate;

import com.railx.model.enums.Gender;

public class PassengerProfile {
    private Long passengerProfileId;
    private Long userId;
    private String fullName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String phone;

    public PassengerProfile() {
    }

    public PassengerProfile(Long passengerProfileId, Long userId,String fullName, LocalDate dateOfBirth, Gender gender, String phone) {
        this.passengerProfileId = passengerProfileId;
        this.userId = userId;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.phone = phone;
    }

    public Long getPassengerProfileId() {
        return passengerProfileId;
    }

    public void setPassengerProfileId(Long passengerProfileId) {
        this.passengerProfileId = passengerProfileId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
