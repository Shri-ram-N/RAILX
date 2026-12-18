package com.railx.service.auth;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

import com.railx.dao.PasswordResetDAO;
import com.railx.dao.UserDAO;
import com.railx.database.TransactionManager;
import com.railx.model.PasswordResetOTP;
import com.railx.model.User;
import com.railx.security.PasswordHasher;
import com.railx.service.email.EmailService;
import com.railx.util.OTPGenerator;

public class PasswordResetService {
    private static final int OTP_VALIDITY_MINUTES = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 5;

    private final UserDAO userDAO;
    private final PasswordResetDAO passwordResetDAO;
    private final PasswordHasher passwordHasher;
    private final EmailService emailService;
    private final TransactionManager transactionManager;

    public PasswordResetService(UserDAO userDAO, PasswordResetDAO passwordResetDAO,PasswordHasher passwordHasher, EmailService emailService,TransactionManager transactionManager) {
        this.userDAO = userDAO;
        this.passwordResetDAO = passwordResetDAO;
        this.passwordHasher = passwordHasher;
        this.emailService = emailService;
        this.transactionManager = transactionManager;
    }

    public void requestPasswordReset(String email) {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Email cannot be empty.");

        String otp = OTPGenerator.generate();
        Long requestId = null;
        String recipient = null;

        try (Connection connection = transactionManager.begin()) {
            try {
                User user = userDAO.findUserByEmail(connection, email.trim().toLowerCase());

                if (user == null) {
                    transactionManager.commit(connection);
                    return;
                }

                LocalDateTime now = LocalDateTime.now();

                passwordResetDAO.deleteExpiredRequests(connection, now);

                boolean recentlyRequested = passwordResetDAO.hasRecentRequest(connection, user.getId(), now.minusSeconds(RESEND_COOLDOWN_SECONDS));

                if (recentlyRequested) {
                    transactionManager.commit(connection);
                    return;
                }

                passwordResetDAO.invalidatePreviousRequests(connection, user.getId());

                String otpHash = passwordHasher.hash(otp);

                requestId = passwordResetDAO.createOtpRequest(connection, user.getId(), otpHash, now.plusMinutes(OTP_VALIDITY_MINUTES));

                if (requestId == null) throw new SQLException("Failed to create OTP request.");
                recipient = user.getEmail();
                transactionManager.commit(connection);

            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
                throw e;
            }
        } 
        catch (SQLException e) {
            throw new IllegalStateException("Unable to process password reset request.", e);
        }

        if (requestId == null) return;

        try {
            String body = """
                    Hello,

                    Your RAILX password reset OTP is: %s

                    This OTP expires in 5 minutes.
                    Do not share this OTP with anyone.

                    If you did not request this, please ignore this email.

                    Regards,
                    RAILX Team
                    """.formatted(otp);

            emailService.sendEmail(recipient, "RAILX Password Reset OTP", body);

        } 
        catch (Exception e) {
            deleteRequestAfterEmailFailure(requestId);
            throw new IllegalStateException("Unable to send OTP email. Please try again later.", e);
        }
    }

    public boolean verifyOtp(String email, String otp) {
        if (email == null || email.isBlank() || otp == null || !otp.matches("\\d{6}")) return false;

        try (Connection connection = transactionManager.begin()) {
            try {
                User user = userDAO.findUserByEmail(connection, email.trim().toLowerCase());

                if (user == null) {
                    transactionManager.commit(connection);
                    return false;
                }

                PasswordResetOTP request = passwordResetDAO.findLatestRequest(connection, user.getId());

                if (request == null) {
                    transactionManager.commit(connection);
                    return false;
                }

                LocalDateTime now = LocalDateTime.now();

                if (!now.isBefore(request.getExpiresAt()) || request.getAttempts() >= MAX_ATTEMPTS || request.isVerified()) {
                    passwordResetDAO.deleteRequest(connection, request.getId());
                    transactionManager.commit(connection);
                    return false;
                }

                if (!passwordHasher.verify(otp, request.getOtpHash())) {
                    passwordResetDAO.incrementAttempts(connection, request.getId());
                    transactionManager.commit(connection);
                    return false;
                }

                if (!passwordResetDAO.markOtpVerified(connection, request.getId())) throw new SQLException("OTP verification failed.");

                transactionManager.commit(connection);
                return true;

            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
                throw e;
            }
        } 
        catch (SQLException e) {
            throw new IllegalStateException("Unable to verify OTP.", e);
        }
    }

    private void deleteRequestAfterEmailFailure(Long requestId) {
        try (Connection connection = transactionManager.begin()) {
            try {
                passwordResetDAO.deleteRequest(connection, requestId);
                transactionManager.commit(connection);
            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
                throw e;
            }
        } 
        catch (SQLException e) {
            throw new IllegalStateException("Failed to clean up OTP request.", e);
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 128|| !password.matches(".*[A-Z].*")|| !password.matches(".*[a-z].*")|| !password.matches(".*\\d.*")|| !password.matches(".*[@#$%^&+=!].*")) {
            throw new IllegalArgumentException("Password must contain 8-128 characters, uppercase, lowercase, digit and special character.");
        }
    }

    public void resetPassword(String email, String newPassword) {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Email cannot be empty.");
        validatePassword(newPassword);

        try (Connection connection = transactionManager.begin()) {
            try {
                User user = userDAO.findUserByEmail(connection, email.trim().toLowerCase());
                if (user == null) throw new IllegalStateException("Password reset session is invalid.");

                PasswordResetOTP request = passwordResetDAO.findLatestRequest(connection, user.getId());

                if (request == null || !request.isVerified() || !LocalDateTime.now().isBefore(request.getExpiresAt())) throw new IllegalStateException("OTP verification expired. Please restart.");

                String hashedPassword = passwordHasher.hash(newPassword);

                boolean updated = userDAO.updatePassword(connection, user.getId(), hashedPassword);

                if (!updated) throw new SQLException("Password update failed.");

                if (!passwordResetDAO.deleteRequest(connection, request.getId())) throw new SQLException("OTP deletion failed.");
                transactionManager.commit(connection);

            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
                throw e;
            }
        } 
        catch (SQLException e) {
            throw new IllegalStateException("Unable to reset password.", e);
        }
    }
}
