package com.railx.dto;

import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.Gender;

public class BookingPassengerResponseDTO {
    private final Long bookingPassengerId;
    private final Long passengerProfileId;
    private final String passengerName;
    private final Integer passengerAge;
    private final Gender passengerGender;
    private final BookingPassengerStatus reservationStatus;
    private final String coachNumber;
    private final Integer berthNumber;
    private final Integer racPosition;

    public BookingPassengerResponseDTO(Long bookingPassengerId, Long passengerProfileId, String passengerName, Integer passengerAge, Gender passengerGender, BookingPassengerStatus reservationStatus, String coachNumber, Integer berthNumber, Integer racPosition) {
        this.bookingPassengerId = bookingPassengerId;
        this.passengerProfileId = passengerProfileId;
        this.passengerName = passengerName;
        this.passengerAge = passengerAge;
        this.passengerGender = passengerGender;
        this.reservationStatus = reservationStatus;
        this.coachNumber = coachNumber;
        this.berthNumber = berthNumber;
        this.racPosition = racPosition;
    }

    public Long getBookingPassengerId() {
        return bookingPassengerId;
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

    public BookingPassengerStatus getReservationStatus() {
        return reservationStatus;
    }

    public Integer getBerthNumber() {
        return berthNumber;
    }

    public String getCoachNumber() {
        return coachNumber;
    }

    public Integer getRacPosition() {
        return racPosition;
    }
}
