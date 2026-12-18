package com.railx.model;

import java.time.LocalDateTime;

public class PasswordResetOTP {
    private Long id;
    private Long userId;
    private String otpHash;
    private LocalDateTime expiresAt;
    private int attempts;
    private boolean verified;
    private LocalDateTime createdAt;

    public PasswordResetOTP(Long id, Long userId, String otpHash, LocalDateTime expiresAt,int attempts, boolean verified, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.otpHash = otpHash;
        this.expiresAt = expiresAt;
        this.attempts = attempts;
        this.verified = verified;
        this.createdAt = createdAt;
    }

    public int getAttempts() {
        return attempts;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public Long getId() {
        return id;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public Long getUserId() {
        return userId;
    }

    public boolean isVerified() {
        return verified;
    }
}
