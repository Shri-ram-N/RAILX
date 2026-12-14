package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.PaymentDAO;
import com.railx.model.Payment;
import com.railx.model.enums.PaymentMethod;
import com.railx.model.enums.PaymentStatus;

public class MySQLPaymentDAO implements PaymentDAO {

    private static final String INSERT_PAYMENT = "insert into payments (booking_id, transaction_reference, idempotency_key, payment_method,amount,payment_status) values (?, ?, ?, ?, ?, ?)";

    private static final String FIND_BY_IDEMPOTENCY_KEY = "select * from payments where idempotency_key = ?";

    private static final String UPDATE_PAYMENT_STATUS = "update payments set payment_status = ? where id = ?";

    private static final String FIND_BY_BOOKING_ID = "select * from payments where booking_id = ? order by created_at desc";

    @Override
    public Long createPayment(Connection connection, Payment payment) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(INSERT_PAYMENT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, payment.getBookingId());
            ps.setString(2, payment.getTransactionReference());
            ps.setString(3, payment.getIdempotencyKey());
            ps.setString(4, payment.getPaymentMethod().name());
            ps.setBigDecimal(5, payment.getAmount());
            ps.setString(6, payment.getPaymentStatus().name());

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) throw new SQLException("Creating payment failed.");

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        throw new SQLException("Creating payment failed, no ID returned.");
    }

    @Override
    public Payment findByIdempotencyKey(Connection connection, String idempotencyKey) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(FIND_BY_IDEMPOTENCY_KEY)) {
            statement.setString(1, idempotencyKey);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) return mapPayment(resultSet);
            }
        }
        return null;
    }

    @Override
    public int updatePaymentStatus(Connection connection, Long paymentId, Payment payment) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPDATE_PAYMENT_STATUS)) {
            ps.setString(1, payment.getPaymentStatus().name());
            ps.setLong(2, paymentId);
            return ps.executeUpdate();
        }
    }

    @Override
    public List<Payment> findPaymentsByBookingId(Connection connection, Long bookingId) throws SQLException {
        List<Payment> payments = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(FIND_BY_BOOKING_ID)) {
            ps.setLong(1, bookingId);
            try (ResultSet resultSet = ps.executeQuery()) {
                while (resultSet.next()) {
                    payments.add(mapPayment(resultSet));
                }
            }
        }
        return payments;
    }

    private Payment mapPayment(ResultSet resultSet) throws SQLException {
        return new Payment(resultSet.getLong("id"),resultSet.getLong("booking_id"),resultSet.getString("transaction_reference"),resultSet.getString("idempotency_key"),PaymentMethod.valueOf(resultSet.getString("payment_method")),resultSet.getBigDecimal("amount"),PaymentStatus.valueOf(resultSet.getString("payment_status")),resultSet.getTimestamp("created_at").toLocalDateTime(),resultSet.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
