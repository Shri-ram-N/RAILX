package com.railx.model;

import java.math.BigDecimal;

import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.Gender;

public class BookingPassenger {
    private Long id;
    private Long bookingId;
    private Long passengerProfileId;
    private String passengerName;
    private Integer passengerAge;
    private Gender passengerGender;
    private BookingPassengerStatus reservationStatus;
    private BigDecimal fare;
    private Integer queuePosition;

    public BookingPassenger() {
    }

    public BookingPassenger(Long id, Long bookingId, Long passengerProfileId, String passengerName, Integer passengerAge, Gender passengerGender, BookingPassengerStatus reservationStatus, BigDecimal fare, Integer queuePosition) {
        this.id = id;
        this.bookingId = bookingId;
        this.passengerProfileId = passengerProfileId;
        this.passengerName = passengerName;
        this.passengerAge = passengerAge;
        this.passengerGender = passengerGender;
        this.reservationStatus = reservationStatus;
        this.fare = fare;
        this.queuePosition = queuePosition;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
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

    public BookingPassengerStatus getReservationStatus() {
        return reservationStatus;
    }

    public void setReservationStatus(BookingPassengerStatus reservationStatus) {
        this.reservationStatus = reservationStatus;
    }

    public BigDecimal getFare() {
        return fare;
    }

    public void setFare(BigDecimal fare) {
        this.fare = fare;
    }

    public Integer getQueuePosition() {
        return queuePosition;
    }

    public void setQueuePosition(Integer queuePosition) {
        this.queuePosition = queuePosition;
    }
}
