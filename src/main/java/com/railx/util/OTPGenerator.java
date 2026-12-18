package com.railx.util;

import java.security.SecureRandom;

public final class OTPGenerator {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private OTPGenerator() {
    }

    public static String generate() {
        int otp = SECURE_RANDOM.nextInt(1_000_000);
        return String.format("%06d", otp);
    }
}
