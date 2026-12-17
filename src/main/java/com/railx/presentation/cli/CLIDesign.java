package com.railx.presentation.cli;

import java.util.List;

public final class CLIDesign {
    private CLIDesign() {}

    public static final String TOP = "╔══════════════════════════════════════════════════════════════════════════════╗";
    public static final String BOTTOM = "╚══════════════════════════════════════════════════════════════════════════════╝";
    public static final String DIVIDER = "-──────────────────────────────────────────────────────────────────────────────-";

    public static String heading(String title) {
        int width = 78;
        int padding = Math.max(0, width - title.length());
        int left = padding / 2;
        int right = padding - left;

        return "║" + " ".repeat(left) + title + " ".repeat(right) + "║";
    }

    public static List<String> header(String title) {
        return List.of(TOP, heading(title), DIVIDER);
    }
}
