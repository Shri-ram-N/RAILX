package com.railx.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;
import com.railx.model.enums.TravelClass;

public class Booking {
    private Long id;
    private String pnr;
    private Long userId;
    private Long trainRunId;
    private Long sourceStopId;
    private Long destinationStopId;
    private TravelClass travelClass;
    private BookingStatus bookingStatus;
    private PaymentStatus paymentStatus;
    private BigDecimal totalFare;
    private LocalDateTime createdAt;
    private LocalDateTime paymentDeadline;

    public Booking() {
    }

    public Booking(Long id, String pnr, Long userId, Long trainRunId, Long sourceStopId,Long destinationStopId, TravelClass travelClass, BookingStatus bookingStatus,PaymentStatus paymentStatus, BigDecimal totalFare, LocalDateTime createdAt, LocalDateTime paymentDeadline) {
        this.id = id;
        this.pnr = pnr;
        this.userId = userId;
        this.trainRunId = trainRunId;
        this.sourceStopId = sourceStopId;
        this.destinationStopId = destinationStopId;
        this.travelClass = travelClass;
        this.bookingStatus = bookingStatus;
        this.paymentStatus = paymentStatus;
        this.totalFare = totalFare;
        this.createdAt = createdAt;
        this.paymentDeadline = paymentDeadline;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getTrainRunId() {
        return trainRunId;
    }

    public void setTrainRunId(Long trainRunId) {
        this.trainRunId = trainRunId;
    }

    public Long getSourceStopId() {
        return sourceStopId;
    }

    public void setSourceStopId(Long sourceStopId) {
        this.sourceStopId = sourceStopId;
    }

    public Long getDestinationStopId() {
        return destinationStopId;
    }

    public void setDestinationStopId(Long destinationStopId) {
        this.destinationStopId = destinationStopId;
    }

    public TravelClass getTravelClass() {
        return travelClass;
    }

    public void setTravelClass(TravelClass travelClass) {
        this.travelClass = travelClass;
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

    public BigDecimal getTotalFare() {
        return totalFare;
    }

    public void setTotalFare(BigDecimal totalFare) {
        this.totalFare = totalFare;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getPaymentDeadline() {
        return paymentDeadline;
    }

    public void setPaymentDeadline(LocalDateTime paymentDeadline) {
        this.paymentDeadline = paymentDeadline;
    }
}
