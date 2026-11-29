package com.example.volunteersmatch.common;

public final class Constants {
    private Constants() {}

    // Firestore collections
    public static final String COL_USERS = "users";
    public static final String COL_EVENTS = "events";
    public static final String COL_REGISTRATIONS = "registrations";
    public static final String COL_NOTIFICATIONS = "notifications";
    public static final String COL_REVIEWS = "reviews";

    // Roles (must match users/{uid}/role of the other team)
    public static final String ROLE_PARTICIPANT = "PARTICIPANT";
    public static final String ROLE_ASSOCIATION = "ASSOCIATION";

    // Registration statuses
    public static final String REG_PENDING = "PENDING";
    public static final String REG_CONFIRMED = "CONFIRMED";
    public static final String REG_REFUSED = "REFUSED";
    public static final String REG_WAITLIST = "WAITLIST";
    public static final String REG_CANCELLED = "CANCELLED";

    // Event statuses
    public static final String EVENT_ACTIVE = "ACTIVE";
    public static final String EVENT_CANCELLED = "CANCELLED";

    public static final String[] CATEGORIES = {"Environment", "Education", "Health", "Community"};

    /** TRUE while testing: lets the association mark attendance before the event ends. Set to false before delivery. */
    public static final boolean ALLOW_ATTENDANCE_ANYTIME = false;

    // Notification types
    public static final String NOTIF_REQUEST = "REQUEST";
    public static final String NOTIF_CONFIRMED = "CONFIRMED";
    public static final String NOTIF_REFUSED = "REFUSED";
    public static final String NOTIF_SPOT_FREED = "SPOT_FREED";
    public static final String NOTIF_EVENT_UPDATED = "EVENT_UPDATED";
    public static final String NOTIF_EVENT_CANCELLED = "EVENT_CANCELLED";
    public static final String NOTIF_REMINDER = "REMINDER";
    public static final String NOTIF_CANCELLATION = "CANCELLATION";
    public static final String NOTIF_ATTENDANCE = "ATTENDANCE";
    public static final String NOTIF_REVIEW = "REVIEW";
}