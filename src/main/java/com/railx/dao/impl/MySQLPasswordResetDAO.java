package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import com.railx.dao.PasswordResetDAO;
import com.railx.model.PasswordResetOTP;

public class MySQLPasswordResetDAO implements PasswordResetDAO {

    private static final String INVALIDATE_PREVIOUS_REQUESTS = "delete from password_reset_otps where user_id = ?";

    private static final String CREATE_OTP_REQUEST = "insert into password_reset_otps (user_id, otp_hash, expires_at) values (?, ?, ?)";

    private static final String FIND_LATEST_REQUEST = "select * from password_reset_otps where user_id = ? order by id desc limit 1 for update";

    private static final String INCREMENT_ATTEMPTS = "update password_reset_otps set attempts = attempts + 1 where id = ? and verified = false";

    private static final String DELETE_REQUEST = "delete from password_reset_otps where id = ?";

    private static final String HAS_RECENT_REQUEST = "select exists(select 1 from password_reset_otps where user_id = ? and created_at >= ?)";

    private static final String DELETE_EXPIRED_REQUESTS = "delete from password_reset_otps where expires_at <= ?";

    private static final String MARK_OTP_VERIFIED = "update password_reset_otps set verified = true where id = ? and verified = false";

    @Override
    public void invalidatePreviousRequests(Connection connection, Long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INVALIDATE_PREVIOUS_REQUESTS)) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    @Override
    public Long createOtpRequest(Connection connection, Long userId, String otpHash, LocalDateTime expiresAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(CREATE_OTP_REQUEST, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, otpHash);
            statement.setTimestamp(3, Timestamp.valueOf(expiresAt));

            int rows = statement.executeUpdate();

            if (rows == 0) return null;

            try (ResultSet resultSet = statement.getGeneratedKeys()) {
                if (resultSet.next()) return resultSet.getLong(1);
            }
        }

        return null;
    }

    @Override
    public PasswordResetOTP findLatestRequest(Connection connection, Long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(FIND_LATEST_REQUEST)) {
            statement.setLong(1, userId);

            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) return null;
                return new PasswordResetOTP(rs.getLong("id"),rs.getLong("user_id"),rs.getString("otp_hash"),rs.getTimestamp("expires_at").toLocalDateTime(),rs.getInt("attempts"),rs.getBoolean("verified"),rs.getTimestamp("created_at").toLocalDateTime());
            }
        }
    }

    @Override
    public boolean incrementAttempts(Connection connection, Long requestId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INCREMENT_ATTEMPTS)) {
            statement.setLong(1, requestId);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean deleteRequest(Connection connection, Long requestId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(DELETE_REQUEST)) {
            statement.setLong(1, requestId);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean hasRecentRequest(Connection connection, Long userId, LocalDateTime requestedAfter) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(HAS_RECENT_REQUEST)) {
            statement.setLong(1, userId);
            statement.setTimestamp(2, Timestamp.valueOf(requestedAfter));

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    @Override
    public int deleteExpiredRequests(Connection connection, LocalDateTime currentTime) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(DELETE_EXPIRED_REQUESTS)) {
            statement.setTimestamp(1, Timestamp.valueOf(currentTime));
            return statement.executeUpdate();
        }
    }

    @Override
    public boolean markOtpVerified(Connection connection, Long requestId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(MARK_OTP_VERIFIED)) {
            ps.setLong(1, requestId);
            return ps.executeUpdate() == 1;
        }
    }
}
