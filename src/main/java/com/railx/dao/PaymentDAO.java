package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.Payment;

public interface PaymentDAO {

    Long createPayment(Connection connection, Payment payment) throws SQLException;

    Payment findByIdempotencyKey(Connection connection, String idempotencyKey) throws SQLException;

    int updatePaymentStatus(Connection connection, Long paymentId, Payment payment) throws SQLException;

    List<Payment> findPaymentsByBookingId(Connection connection, Long bookingId) throws SQLException;
}