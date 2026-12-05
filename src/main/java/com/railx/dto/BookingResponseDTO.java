package com.railx.dto;

import java.math.BigDecimal;
import java.util.List;

import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;

public class BookingResponseDTO {
    private String pnr;
    private String trainName;
    private String sourceStation;
    private String destinationStation;
    private List<PassengerDTO> passengerDetails;
    private BigDecimal totalFare;
    private BookingStatus bookingStatus;
    private PaymentStatus paymentStatus;

    public BookingResponseDTO() {
    }

    public BookingResponseDTO(String pnr, String trainName, String sourceStation, String destinationStation, List<PassengerDTO> passengerDetails, BigDecimal totalFare, BookingStatus bookingStatus, PaymentStatus paymentStatus) {
        this.pnr = pnr;
        this.trainName = trainName;
        this.sourceStation = sourceStation;
        this.destinationStation = destinationStation;
        this.passengerDetails = passengerDetails;
        this.totalFare = totalFare;
        this.bookingStatus = bookingStatus;
        this.paymentStatus = paymentStatus;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainName(String trainName) {
        this.trainName = trainName;
    }

    public String getSourceStation() {
        return sourceStation;
    }

    public void setSourceStation(String sourceStation) {
        this.sourceStation = sourceStation;
    }

    public String getDestinationStation() {
        return destinationStation;
    }

    public void setDestinationStation(String destinationStation) {
        this.destinationStation = destinationStation;
    }

    public List<PassengerDTO> getPassengerDetails() {
        return passengerDetails;
    }

    public void setPassengerDetails(List<PassengerDTO> passengerDetails) {
        this.passengerDetails = passengerDetails;
    }

    public BigDecimal getTotalFare() {
        return totalFare;
    }

    public void setTotalFare(BigDecimal totalFare) {
        this.totalFare = totalFare;
    }

    public BookingStatus getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(BookingStatus bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }
}
