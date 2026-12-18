package com.railx.util;

import java.time.format.DateTimeFormatter;

public final class DateFormats {

    private DateFormats() {}

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
}
