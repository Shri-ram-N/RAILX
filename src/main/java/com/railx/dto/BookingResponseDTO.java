package com.railx.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;
import com.railx.model.enums.TravelClass;

public class BookingResponseDTO {
    private final String pnr;
    private final String trainName;
    private final String sourceStation;
    private final String destinationStation;
    private final List<PassengerDTO> passengerDetails;
    private final BigDecimal totalFare;
    private final BookingStatus bookingStatus;
    private final PaymentStatus paymentStatus;
    private final LocalDate journeyDate;
    private final TravelClass travelClass;

    public BookingResponseDTO(String pnr, String trainName, String sourceStation, String destinationStation, List<PassengerDTO> passengerDetails, BigDecimal totalFare, BookingStatus bookingStatus, PaymentStatus paymentStatus, LocalDate journeyDate, TravelClass travelClass) {
        this.pnr = pnr;
        this.trainName = trainName;
        this.sourceStation = sourceStation;
        this.destinationStation = destinationStation;
        this.passengerDetails = List.copyOf(passengerDetails);
        this.totalFare = totalFare;
        this.bookingStatus = bookingStatus;
        this.paymentStatus = paymentStatus;
        this.journeyDate = journeyDate;
        this.travelClass = travelClass;
    }

    public String getPnr() {
        return pnr;
    }

    public String getTrainName() {
        return trainName;
    }

    public String getSourceStation() {
        return sourceStation;
    }

    public String getDestinationStation() {
        return destinationStation;
    }

    public List<PassengerDTO> getPassengerDetails() {
        return passengerDetails;
    }

    public BigDecimal getTotalFare() {
        return totalFare;
    }

    public BookingStatus getBookingStatus() {
        return bookingStatus;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDate getJourneyDate() {
        return journeyDate;
    }

    public TravelClass getTravelClass() {
        return travelClass;
    }
}
