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

    public BookingPassengerResponseDTO(Long bookingPassengerId, Long passengerProfileId, String passengerName, Integer passengerAge, Gender passengerGender, BookingPassengerStatus reservationStatus) {
        this.bookingPassengerId = bookingPassengerId;
        this.passengerProfileId = passengerProfileId;
        this.passengerName = passengerName;
        this.passengerAge = passengerAge;
        this.passengerGender = passengerGender;
        this.reservationStatus = reservationStatus;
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
}
