package com.example.adminapp.utils;

/**
 * Application-wide constants including the single Firebase Realtime Database base URL,
 * dropdown options, and Activity intent keys.
 */
public final class Constants {

    private Constants() {
        // Prevent instantiation
    }

    /**
     * Single Firebase Realtime Database base URL constant.
     * Replace with your own Firebase RTDB URL (e.g., "https://YOUR_PROJECT_ID-default-rtdb.firebaseio.com/").
     */
    public static final String FIREBASE_BASE_URL =
            "https://eventdata-b0169-default-rtdb.firebaseio.com/";

    /**
     * Returns the full Firebase REST endpoint for events ("<baseUrl>/events.json").
     */
    public static String getEventsEndpoint() {
        String base = FIREBASE_BASE_URL == null ? "" : FIREBASE_BASE_URL.trim();
        if (!base.endsWith("/")) {
            base = base + "/";
        }
        return base + "events.json";
    }

    // Event Dropdown Options
    public static final String[] EVENT_TYPES = {
            "Conference",
            "Workshop",
            "Seminar",
            "Social",
            "Other"
    };

    public static final String[] EVENT_STATUSES = {
            "Upcoming",
            "Completed",
            "Cancelled"
    };

    // Session Dropdown Options
    public static final String[] SESSION_TYPES = {
            "Workshop",
            "Presentation",
            "Panel Discussion",
            "Networking",
            "Keynote",
            "Others"
    };

    // Intent Extra Keys
    public static final String EXTRA_EVENT_ID = "extra_event_id";
    public static final String EXTRA_EVENT = "extra_event";
    public static final String EXTRA_SESSION = "extra_session";
    public static final String EXTRA_IS_EDIT_MODE = "extra_is_edit_mode";
    public static final String EXTRA_EVENT_NAME = "extra_event_name";
}
