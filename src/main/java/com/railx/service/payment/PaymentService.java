package com.railx.service.payment;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BookingDAO;
import com.railx.dao.PaymentDAO;
import com.railx.database.TransactionManager;
import com.railx.event.ApplicationEventPublisher;
import com.railx.event.payment.PaymentProcessedEvent;
import com.railx.model.Booking;
import com.railx.model.Payment;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentMethod;
import com.railx.model.enums.PaymentStatus;
import com.railx.service.auth.SessionManager;

public class PaymentService {
    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);
    private final TransactionManager transactionManager;
    private final BookingDAO bookingDAO;
    private final PaymentDAO paymentDAO;
    private final PaymentGateway paymentGateway;
    private final SessionManager sessionManager;
    private final ApplicationEventPublisher applicationEventPublisher;

    public PaymentService(TransactionManager transactionManager, BookingDAO bookingDAO, PaymentDAO paymentDAO, PaymentGateway paymentGateway, SessionManager sessionManager, ApplicationEventPublisher applicationEventPublisher) {
        this.transactionManager = transactionManager;
        this.bookingDAO = bookingDAO;
        this.paymentDAO = paymentDAO;
        this.paymentGateway = paymentGateway;
        this.sessionManager = sessionManager;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    public Payment processPayment(Long bookingId, PaymentMethod paymentMethod, String idempotencyKey) throws SQLException {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");
        Objects.requireNonNull(paymentMethod, "Payment method cannot be null");
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 64) throw new IllegalArgumentException("Invalid idempotency key");
        Connection connection = null;

        try {
            connection = transactionManager.begin();
            Booking booking = bookingDAO.findByIdForUpdate(connection, bookingId);
            if (booking == null) throw new IllegalArgumentException("Booking not found");

            if (!booking.getUserId().equals(userId)) throw new SecurityException("You cannot pay for another user's booking");
            Payment existingPayment = paymentDAO.findByIdempotencyKey(connection, idempotencyKey);

            if (existingPayment != null) {
                if (!existingPayment.getBookingId().equals(bookingId)) throw new IllegalArgumentException("Idempotency key already used");
                transactionManager.commit(connection);
                return existingPayment;
            }
            
            if (booking.getBookingStatus() == BookingStatus.CANCELLED) throw new IllegalStateException("Cannot pay for a cancelled booking");
            if (booking.getBookingStatus() == BookingStatus.PARTIALLY_CANCELLED) throw new IllegalStateException("Payment after partial cancellation is not supported");
            if (booking.getBookingStatus() == BookingStatus.EXPIRED) throw new IllegalStateException("Booking has expired");
            if (booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT) throw new IllegalStateException("Booking is not awaiting payment");
            if (booking.getPaymentDeadline() == null || !LocalDateTime.now().isBefore(booking.getPaymentDeadline())) throw new IllegalStateException("Payment deadline has expired");

            if (booking.getPaymentStatus() == PaymentStatus.SUCCESS) throw new IllegalStateException("Booking is already paid");

            Payment payment = new Payment();
            payment.setBookingId(bookingId);
            payment.setTransactionReference("RX-PAY-"+UUID.randomUUID());
            payment.setIdempotencyKey(idempotencyKey);
            payment.setPaymentMethod(paymentMethod);
            payment.setAmount(booking.getTotalFare());
            payment.setPaymentStatus(PaymentStatus.PENDING);

            Long paymentId = paymentDAO.createPayment(connection, payment);
            payment.setId(paymentId);

            PaymentStatus status = paymentGateway.processPayment(payment);
            if (status == null) throw new SQLException("Payment gateway returned null status");
            payment.setPaymentStatus(status);
            if (paymentDAO.updatePaymentStatus(connection, paymentId, payment) != 1) throw new SQLException("Failed to update payment status");
            if (bookingDAO.updatePaymentStatus(connection, bookingId, status) != 1) throw new SQLException("Failed to update booking payment status");
            if (status == PaymentStatus.SUCCESS) {
                if (bookingDAO.updateBookingStatus(connection, bookingId, BookingStatus.CONFIRMED) != 1) throw new SQLException("Failed to confirm booking");
            }
            transactionManager.commit(connection);
            try {
                applicationEventPublisher.publish(new PaymentProcessedEvent(payment.getId(),bookingId,userId,payment.getTransactionReference(),payment.getAmount(),payment.getPaymentMethod(),payment.getPaymentStatus()));
                logger.info("Payment event published. User ID: {}", userId);
            }
            catch (RuntimeException e) {
                logger.error("Failed to publish payment event. Payment ID: {}", payment.getId(), e);
            }
            return payment;
        } 
        catch (SQLException | RuntimeException e) {

            if (connection != null) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
            }

            logger.error("Payment processing failed for booking {}", bookingId, e);
            throw e;

        } 
        finally {
            if (connection != null) {
                try {
                    connection.close();
                } 
                catch (SQLException e) {
                    logger.warn("Failed to close database connection", e);
                }
            }
        }
    }
}
