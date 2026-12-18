package com.railx.util;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class DashboardUtils {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private DashboardUtils() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(IST);
    }

    public static String getCurrentTime() {
        return now().format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
    }

    public static String getCurrentDate() {
        return now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy"));
    }
}
