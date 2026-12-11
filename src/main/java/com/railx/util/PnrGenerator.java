package com.railx.util;

import java.security.SecureRandom;

public class PnrGenerator {

    private static final String ALPHA = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PnrGenerator(){
    }

    public static String generate(){
        StringBuilder sb = new StringBuilder("RX");
        for (int i=0;i<10;i++) {
            int idx = RANDOM.nextInt(ALPHA.length());
            sb.append(ALPHA.charAt(idx));
        }
        return sb.toString();
    }
}
