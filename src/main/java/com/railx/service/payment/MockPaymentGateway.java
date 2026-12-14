package com.railx.service.payment;

import java.util.concurrent.ThreadLocalRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.model.Payment;
import com.railx.model.enums.PaymentStatus;

public class MockPaymentGateway implements PaymentGateway {
    private static final Logger logger = LoggerFactory.getLogger(MockPaymentGateway.class);

    @Override
    public PaymentStatus processPayment(Payment payment) {
        boolean successful = ThreadLocalRandom.current().nextInt(100) < 80;
        PaymentStatus status = successful ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
        logger.info("Payment {}: {}", payment.getTransactionReference(), status);
        return status;
    }
}