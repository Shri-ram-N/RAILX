package com.railx.service.payment;

import com.railx.model.Payment;
import com.railx.model.enums.PaymentStatus;

public interface PaymentGateway {
    PaymentStatus processPayment(Payment payment);
    
}