package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

import com.railx.model.PasswordResetOTP;

public interface PasswordResetDAO {

    void invalidatePreviousRequests(Connection connection, Long userId) throws SQLException;

    Long createOtpRequest(Connection connection, Long userId, String otpHash, LocalDateTime expiresAt) throws SQLException;

    PasswordResetOTP findLatestRequest(Connection connection, Long userId) throws SQLException;

    boolean incrementAttempts(Connection connection, Long requestId) throws SQLException;

    boolean deleteRequest(Connection connection, Long requestId) throws SQLException;

    boolean hasRecentRequest(Connection connection, Long userId, LocalDateTime requestedAfter) throws SQLException;

    int deleteExpiredRequests(Connection connection, LocalDateTime currentTime) throws SQLException;

    boolean markOtpVerified(Connection connection, Long requestId) throws SQLException;
}
