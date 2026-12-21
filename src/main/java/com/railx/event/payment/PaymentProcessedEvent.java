package com.railx.event.payment;

import java.math.BigDecimal;

import com.railx.event.ApplicationEvent;
import com.railx.model.enums.PaymentMethod;
import com.railx.model.enums.PaymentStatus;

public class PaymentProcessedEvent extends ApplicationEvent {
    private final Long paymentId;
    private final Long bookingId;
    private final Long userId;
    private final String transactionReference;
    private final BigDecimal amount;
    private final PaymentMethod paymentMethod;
    private final PaymentStatus paymentStatus;

    public PaymentProcessedEvent(Long paymentId, Long bookingId, Long userId, String transactionReference, BigDecimal amount, PaymentMethod paymentMethod, PaymentStatus paymentStatus) {
        super();
        this.paymentId = paymentId;
        this.bookingId = bookingId;
        this.userId = userId;
        this.transactionReference = transactionReference;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }
}
