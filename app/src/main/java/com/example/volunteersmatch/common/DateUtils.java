package com.example.volunteersmatch.common;

import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.Locale;

public final class DateUtils {
    private DateUtils() {}

    private static final Locale L = Locale.ENGLISH;

    public static String dayMonth(Timestamp t) {          // 21 Nov
        return new SimpleDateFormat("dd MMM", L).format(t.toDate());
    }

    public static String fullDate(Timestamp t) {          // Sat, 21 Nov 2026
        return new SimpleDateFormat("EEE, dd MMM yyyy", L).format(t.toDate());
    }

    public static String shortDate(Timestamp t) {         // Sat, 21 Nov
        return new SimpleDateFormat("EEE, dd MMM", L).format(t.toDate());
    }

    public static String time(Timestamp t) {              // 09:00
        return new SimpleDateFormat("HH:mm", L).format(t.toDate());
    }

    public static String timeRange(Timestamp s, Timestamp e) {   // 09:00–12:00
        return time(s) + "–" + time(e);
    }

    public static double hoursBetween(Timestamp s, Timestamp e) {
        return (e.toDate().getTime() - s.toDate().getTime()) / 3600000.0;
    }

    /** True if [aS, aE] and [bS, bE] overlap. */
    public static boolean overlaps(Timestamp aS, Timestamp aE, Timestamp bS, Timestamp bE) {
        return aS.compareTo(bE) < 0 && bS.compareTo(aE) < 0;
    }
}