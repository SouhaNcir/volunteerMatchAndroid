package com.example.volunteersmatch.common;

import java.util.Locale;

public final class EventUi {
    private EventUi() {}

    public static String emoji(String category) {
        if ("Environment".equals(category)) return "🌿";
        if ("Education".equals(category)) return "📚";
        if ("Health".equals(category)) return "❤️";
        if ("Community".equals(category)) return "🤝";
        return "✨";
    }

    /** Pastel background color for the thumbnail. */
    public static int color(String category) {
        if ("Environment".equals(category)) return 0xFFD9F5A0;
        if ("Education".equals(category)) return 0xFFCBD9FF;
        if ("Health".equals(category)) return 0xFFFFD0E1;
        if ("Community".equals(category)) return 0xFFFFE9A0;
        return 0xFFECECE0;
    }

    /** 3.0 -> "3h", 1.5 -> "1.5h" */
    public static String formatHours(double h) {
        if (Math.abs(h - Math.rint(h)) < 0.01) {
            return ((int) Math.rint(h)) + "h";
        }
        return String.format(Locale.ENGLISH, "%.1fh", h);
    }
}