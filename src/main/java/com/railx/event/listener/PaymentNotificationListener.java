package com.railx.event.listener;

import java.sql.Connection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.UserDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.event.ApplicationEventListener;
import com.railx.event.payment.PaymentProcessedEvent;
import com.railx.model.User;
import com.railx.model.enums.PaymentStatus;
import com.railx.service.email.EmailService;

public class PaymentNotificationListener implements ApplicationEventListener<PaymentProcessedEvent> {
    private static final Logger logger = LoggerFactory.getLogger(PaymentNotificationListener.class);
    private final EmailService emailService;
    private final UserDAO userDAO;
    private final DatabaseConnectionManager connectionManager;

    public PaymentNotificationListener(EmailService emailService, UserDAO userDAO, DatabaseConnectionManager connectionManager) {
        this.emailService = emailService;
        this.userDAO = userDAO;
        this.connectionManager = connectionManager;
    }

    @Override
    public void onEvent(PaymentProcessedEvent event) {
        try (Connection connection = connectionManager.getConnection()) {
            User user = userDAO.findUserById(connection, event.getUserId());

            if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
                logger.warn("User email unavailable. User ID: {}", event.getUserId());
                return;
            }

            boolean successful = event.getPaymentStatus() == PaymentStatus.SUCCESS;

            String subject = successful ? "RAILX Payment Successful - Booking " + event.getBookingId() : "RAILX Payment Failed - Booking " + event.getBookingId();

            String body = """
                    Hello,

                    %s

                    PAYMENT DETAILS
                    ----------------------------------------
                    Booking ID: %s
                    Transaction Reference: %s
                    Amount: Rs. %s
                    Payment Method: %s
                    Payment Status: %s

                    %s

                    Thank you for choosing RAILX.

                    RAILX Support Team
                    """.formatted(
                    successful ? "Your payment has been completed successfully." : "Unfortunately, your payment could not be completed.",
                    event.getBookingId(),
                    event.getTransactionReference(),
                    event.getAmount(),
                    event.getPaymentMethod().name().replace("_", ""),
                    event.getPaymentStatus(),
                    successful ? "Your booking is now confirmed. Have a safe journey!" : "Please try again if your booking is still awaiting payment."
            );

            emailService.sendEmail(user.getEmail(), subject, body);

            logger.info("Payment notification sent. Payment ID: {}, Status: {}", event.getPaymentId(), event.getPaymentStatus());
        }
        catch (Exception e) {
            logger.error("Failed to send payment notification. Payment ID: {}", event.getPaymentId(), e);
        }
    }
}
