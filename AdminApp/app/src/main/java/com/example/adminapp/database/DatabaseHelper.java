package com.example.adminapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.adminapp.models.Event;
import com.example.adminapp.models.Session;
import com.example.adminapp.utils.ValidationUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SQLite persistence helper managing Events and Sessions.
 * Enforces foreign key constraints (PRAGMA foreign_keys=ON) so deleting an Event
 * automatically cascade-deletes all linked Sessions.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "event_manager_admin.db";
    private static final int DATABASE_VERSION = 1;

    // Events table & columns
    public static final String TABLE_EVENTS = "events";
    public static final String COL_EVENT_ID = "id";
    public static final String COL_EVENT_NAME = "name";
    public static final String COL_EVENT_DATE = "date";
    public static final String COL_EVENT_LOCATION = "location";
    public static final String COL_EVENT_ORGANISER = "organiser";
    public static final String COL_EVENT_TYPE = "type";
    public static final String COL_EVENT_STATUS = "status";
    public static final String COL_EVENT_DESCRIPTION = "description";
    public static final String COL_EVENT_EMAIL = "contact_email";
    public static final String COL_EVENT_PHONE = "contact_phone";

    // Sessions table & columns
    public static final String TABLE_SESSIONS = "sessions";
    public static final String COL_SESSION_ID = "session_id";
    public static final String COL_SESSION_EVENT_ID = "event_id";
    public static final String COL_SESSION_NAME = "name";
    public static final String COL_SESSION_TIME = "time";
    public static final String COL_SESSION_SPEAKER = "speaker";
    public static final String COL_SESSION_ROOM = "room";
    public static final String COL_SESSION_TYPE = "type";
    public static final String COL_SESSION_DESCRIPTION = "description";

    private static final String COL_SESSION_COUNT = "session_count";
    private static final String PREFS_NAME = "admin_app_prefs";
    private static final String KEY_SAMPLE_SEEDED = "sample_events_seeded_v1";

    private static DatabaseHelper instance;

    /**
     * Returns the application-wide singleton DatabaseHelper instance.
     */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enable foreign key constraint enforcement on every connection for ON DELETE CASCADE.
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) {
            // Explicitly ensure PRAGMA foreign_keys is active on writable database connections.
            db.execSQL("PRAGMA foreign_keys=ON;");
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createEventsTable = "CREATE TABLE " + TABLE_EVENTS + " ("
                + COL_EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_EVENT_NAME + " TEXT NOT NULL, "
                + COL_EVENT_DATE + " TEXT NOT NULL, "
                + COL_EVENT_LOCATION + " TEXT NOT NULL, "
                + COL_EVENT_ORGANISER + " TEXT NOT NULL, "
                + COL_EVENT_TYPE + " TEXT NOT NULL, "
                + COL_EVENT_STATUS + " TEXT NOT NULL, "
                + COL_EVENT_DESCRIPTION + " TEXT DEFAULT '', "
                + COL_EVENT_EMAIL + " TEXT DEFAULT '', "
                + COL_EVENT_PHONE + " TEXT DEFAULT ''"
                + ");";

        String createSessionsTable = "CREATE TABLE " + TABLE_SESSIONS + " ("
                + COL_SESSION_ID + " TEXT PRIMARY KEY, "
                + COL_SESSION_EVENT_ID + " INTEGER NOT NULL, "
                + COL_SESSION_NAME + " TEXT NOT NULL, "
                + COL_SESSION_TIME + " TEXT NOT NULL, "
                + COL_SESSION_SPEAKER + " TEXT DEFAULT '', "
                + COL_SESSION_ROOM + " TEXT DEFAULT '', "
                + COL_SESSION_TYPE + " TEXT NOT NULL, "
                + COL_SESSION_DESCRIPTION + " TEXT DEFAULT '', "
                + "FOREIGN KEY(" + COL_SESSION_EVENT_ID + ") REFERENCES "
                + TABLE_EVENTS + "(" + COL_EVENT_ID + ") ON DELETE CASCADE"
                + ");";

        String createSessionsIndex = "CREATE INDEX idx_sessions_event_id ON "
                + TABLE_SESSIONS + "(" + COL_SESSION_EVENT_ID + ");";

        db.execSQL(createEventsTable);
        db.execSQL(createSessionsTable);
        db.execSQL(createSessionsIndex);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SESSIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        onCreate(db);
    }

    /**
     * Inserts 2 sample events with linked sessions once on first launch when the database is empty,
     * making it easy to preview and test Firebase Cloud Sync immediately.
     */
    public synchronized void seedSampleDataIfNeeded(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_SAMPLE_SEEDED, false)) {
            return;
        }
        if (!queryEvents(null, null, null).isEmpty()) {
            prefs.edit().putBoolean(KEY_SAMPLE_SEEDED, true).apply();
            return;
        }

        Event event1 = new Event(
                0,
                "Tech Summit 2026",
                "25/12/2026",
                "Hall A, Greenwich Campus",
                "Greenwich CS",
                "Conference",
                "Upcoming",
                "Annual technology and AI innovation summit.",
                "admin@gre.ac.uk",
                "0123456789"
        );
        long event1Id = insertEvent(event1);
        if (event1Id > 0) {
            insertSession(new Session(
                    "SES-1001", event1Id, "AI Keynote", "09:00 - 10:30",
                    "Dr. Tuan", "Room 101", "Keynote",
                    "Opening keynote on applied generative AI."
            ));
            insertSession(new Session(
                    "SES-1002", event1Id, "Mobile Cloud Architecture", "11:00 - 12:30",
                    "Ms. Linh", "Lab 204", "Workshop",
                    "Hands-on SQLite & Firebase Realtime Database sync."
            ));
        }

        Event event2 = new Event(
                0,
                "Spring Career Fair 2026",
                "15/05/2026",
                "Main Atrium",
                "Student Union",
                "Social",
                "Upcoming",
                "Meet tech recruiters, alumni, and project mentors.",
                "careers@gre.ac.uk",
                "+44 20 8331 8000"
        );
        long event2Id = insertEvent(event2);
        if (event2Id > 0) {
            insertSession(new Session(
                    "SES-1003", event2Id, "CV & Portfolio Clinic", "14:00 - 15:30",
                    "Mr. David", "Room 302", "Panel Discussion",
                    "Live portfolio reviews and interview tips."
            ));
        }

        prefs.edit().putBoolean(KEY_SAMPLE_SEEDED, true).apply();
    }

    // ==================== EVENT CRUD & QUERIES ====================

    /**
     * Inserts a new Event into SQLite and updates the Event object's generated id.
     */
    public long insertEvent(Event event) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildEventContentValues(event);
        long newId = db.insert(TABLE_EVENTS, null, values);
        if (newId != -1) {
            event.setId(newId);
        }
        return newId;
    }

    /**
     * Updates an existing Event record in SQLite.
     */
    public int updateEvent(Event event) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildEventContentValues(event);
        return db.update(
                TABLE_EVENTS,
                values,
                COL_EVENT_ID + " = ?",
                new String[]{String.valueOf(event.getId())}
        );
    }

    /**
     * Deletes an Event by ID. Thanks to ON DELETE CASCADE, SQLite automatically deletes
     * all rows in the sessions table referencing this event_id.
     */
    public int deleteEvent(long eventId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                TABLE_EVENTS,
                COL_EVENT_ID + " = ?",
                new String[]{String.valueOf(eventId)}
        );
    }

    /**
     * Checks if another event already exists with the same Name (case-insensitive) AND Date.
     *
     * @param name           Event name to check.
     * @param date           Event date (DD/MM/YYYY) to check.
     * @param excludeEventId ID of the current event when editing (-1 when creating new).
     */
    public boolean isDuplicateEvent(String name, String date, long excludeEventId) {
        SQLiteDatabase db = getReadableDatabase();
        String normalizedName = ValidationUtils.safeTrim(name).toLowerCase(Locale.ROOT);
        String normalizedDate = ValidationUtils.safeTrim(date);

        String sql = "SELECT 1 FROM " + TABLE_EVENTS
                + " WHERE LOWER(TRIM(" + COL_EVENT_NAME + ")) = ?"
                + " AND TRIM(" + COL_EVENT_DATE + ") = ?"
                + " AND " + COL_EVENT_ID + " != ? LIMIT 1";

        try (Cursor cursor = db.rawQuery(sql, new String[]{
                normalizedName,
                normalizedDate,
                String.valueOf(excludeEventId)
        })) {
            return cursor.moveToFirst();
        }
    }

    /**
     * Retrieves a single Event along with its linked Sessions and session count.
     */
    public Event getEventById(long eventId) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT * FROM " + TABLE_EVENTS + " WHERE " + COL_EVENT_ID + " = ? LIMIT 1";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(eventId)})) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            Event event = readEventFromCursor(cursor);
            List<Session> sessions = getSessionsForEvent(eventId);
            event.setSessions(sessions);
            event.setSessionCount(sessions.size());
            return event;
        }
    }

    /**
     * Queries events with optional real-time basic search (name/description) and
     * advanced filters (date and/or organiser). Each returned Event includes its session count.
     */
    public List<Event> queryEvents(String basicQuery, String dateFilter, String organiserFilter) {
        SQLiteDatabase db = getReadableDatabase();
        StringBuilder where = new StringBuilder();
        List<String> args = new ArrayList<>();

        if (ValidationUtils.isNotBlank(basicQuery)) {
            String pattern = "%" + basicQuery.trim().toLowerCase(Locale.ROOT) + "%";
            where.append("(LOWER(e.").append(COL_EVENT_NAME).append(") LIKE ? OR LOWER(e.")
                    .append(COL_EVENT_DESCRIPTION).append(") LIKE ?)");
            args.add(pattern);
            args.add(pattern);
        }

        if (ValidationUtils.isNotBlank(dateFilter)) {
            if (where.length() > 0) {
                where.append(" AND ");
            }
            where.append("TRIM(e.").append(COL_EVENT_DATE).append(") LIKE ?");
            args.add("%" + dateFilter.trim() + "%");
        }

        if (ValidationUtils.isNotBlank(organiserFilter)) {
            if (where.length() > 0) {
                where.append(" AND ");
            }
            where.append("LOWER(e.").append(COL_EVENT_ORGANISER).append(") LIKE ?");
            args.add("%" + organiserFilter.trim().toLowerCase(Locale.ROOT) + "%");
        }

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT e.*, COUNT(s.").append(COL_SESSION_ID).append(") AS ")
                .append(COL_SESSION_COUNT)
                .append(" FROM ").append(TABLE_EVENTS).append(" e ")
                .append("LEFT JOIN ").append(TABLE_SESSIONS).append(" s ON e.")
                .append(COL_EVENT_ID).append(" = s.").append(COL_SESSION_EVENT_ID);

        if (where.length() > 0) {
            sql.append(" WHERE ").append(where);
        }

        sql.append(" GROUP BY e.").append(COL_EVENT_ID)
                .append(" ORDER BY e.").append(COL_EVENT_ID).append(" DESC");

        List<Event> events = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (cursor.moveToNext()) {
                Event event = readEventFromCursor(cursor);
                int countIdx = cursor.getColumnIndex(COL_SESSION_COUNT);
                if (countIdx >= 0) {
                    event.setSessionCount(cursor.getInt(countIdx));
                }
                events.add(event);
            }
        }
        return events;
    }

    /**
     * Loads every Event together with its nested Session objects for full Firebase cloud sync.
     */
    public List<Event> getAllEventsWithSessions() {
        List<Event> events = queryEvents(null, null, null);
        for (Event event : events) {
            event.setSessions(getSessionsForEvent(event.getId()));
        }
        return events;
    }

    // ==================== SESSION CRUD & QUERIES ====================

    /**
     * Generates the next unique Session ID in the format "SES-XXXX" (e.g., "SES-1001").
     */
    public String generateNextSessionId() {
        SQLiteDatabase db = getReadableDatabase();
        int maxNumber = 1000;
        String sql = "SELECT " + COL_SESSION_ID + " FROM " + TABLE_SESSIONS;
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                String existing = cursor.getString(0);
                if (existing != null && existing.startsWith("SES-")) {
                    try {
                        int num = Integer.parseInt(existing.substring(4));
                        if (num > maxNumber) {
                            maxNumber = num;
                        }
                    } catch (NumberFormatException ignored) {
                        // Ignore custom non-numeric IDs
                    }
                }
            }
        }
        int candidate = maxNumber + 1;
        while (isSessionIdExists("SES-" + candidate, null)) {
            candidate++;
        }
        return "SES-" + candidate;
    }

    /**
     * Checks whether a session ID already exists in the sessions table.
     */
    public boolean isSessionIdExists(String sessionId, String excludeSessionId) {
        if (!ValidationUtils.isNotBlank(sessionId)) {
            return false;
        }
        SQLiteDatabase db = getReadableDatabase();
        String trimmedId = sessionId.trim();
        if (ValidationUtils.isNotBlank(excludeSessionId)) {
            String sql = "SELECT 1 FROM " + TABLE_SESSIONS
                    + " WHERE LOWER(TRIM(" + COL_SESSION_ID + ")) = LOWER(?)"
                    + " AND LOWER(TRIM(" + COL_SESSION_ID + ")) != LOWER(?) LIMIT 1";
            try (Cursor cursor = db.rawQuery(sql, new String[]{trimmedId, excludeSessionId.trim()})) {
                return cursor.moveToFirst();
            }
        } else {
            String sql = "SELECT 1 FROM " + TABLE_SESSIONS
                    + " WHERE LOWER(TRIM(" + COL_SESSION_ID + ")) = LOWER(?) LIMIT 1";
            try (Cursor cursor = db.rawQuery(sql, new String[]{trimmedId})) {
                return cursor.moveToFirst();
            }
        }
    }

    /**
     * Inserts a new Session linked to an existing Event.
     */
    public boolean insertSession(Session session) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildSessionContentValues(session);
        long result = db.insert(TABLE_SESSIONS, null, values);
        return result != -1;
    }

    /**
     * Updates an existing Session. Supports changing the Session ID if edited.
     */
    public int updateSession(String originalSessionId, Session session) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildSessionContentValues(session);
        return db.update(
                TABLE_SESSIONS,
                values,
                COL_SESSION_ID + " = ?",
                new String[]{originalSessionId}
        );
    }

    /**
     * Deletes a single Session by its Session ID.
     */
    public int deleteSession(String sessionId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                TABLE_SESSIONS,
                COL_SESSION_ID + " = ?",
                new String[]{sessionId}
        );
    }

    /**
     * Returns all Sessions belonging to a given Event, ordered chronologically by time.
     */
    public List<Session> getSessionsForEvent(long eventId) {
        return searchSessionsForEvent(eventId, null);
    }

    /**
     * Searches Sessions within a specific Event by session name or description.
     */
    public List<Session> searchSessionsForEvent(long eventId, String query) {
        SQLiteDatabase db = getReadableDatabase();
        List<Session> sessions = new ArrayList<>();

        String sql;
        String[] args;
        if (ValidationUtils.isNotBlank(query)) {
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            sql = "SELECT * FROM " + TABLE_SESSIONS
                    + " WHERE " + COL_SESSION_EVENT_ID + " = ?"
                    + " AND (LOWER(" + COL_SESSION_NAME + ") LIKE ? OR LOWER("
                    + COL_SESSION_DESCRIPTION + ") LIKE ?)"
                    + " ORDER BY " + COL_SESSION_TIME + " ASC, " + COL_SESSION_ID + " ASC";
            args = new String[]{String.valueOf(eventId), pattern, pattern};
        } else {
            sql = "SELECT * FROM " + TABLE_SESSIONS
                    + " WHERE " + COL_SESSION_EVENT_ID + " = ?"
                    + " ORDER BY " + COL_SESSION_TIME + " ASC, " + COL_SESSION_ID + " ASC";
            args = new String[]{String.valueOf(eventId)};
        }

        try (Cursor cursor = db.rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                sessions.add(readSessionFromCursor(cursor));
            }
        }
        return sessions;
    }

    /**
     * Returns the total number of sessions currently linked to the given Event.
     */
    public int getSessionCountForEvent(long eventId) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + TABLE_SESSIONS
                + " WHERE " + COL_SESSION_EVENT_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(eventId)})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    // ==================== CURSOR & CONTENT VALUE MAPPERS ====================

    private ContentValues buildEventContentValues(Event event) {
        ContentValues values = new ContentValues();
        values.put(COL_EVENT_NAME, ValidationUtils.safeTrim(event.getName()));
        values.put(COL_EVENT_DATE, ValidationUtils.safeTrim(event.getDate()));
        values.put(COL_EVENT_LOCATION, ValidationUtils.safeTrim(event.getLocation()));
        values.put(COL_EVENT_ORGANISER, ValidationUtils.safeTrim(event.getOrganiser()));
        values.put(COL_EVENT_TYPE, ValidationUtils.safeTrim(event.getType()));
        values.put(COL_EVENT_STATUS, ValidationUtils.safeTrim(event.getStatus()));
        values.put(COL_EVENT_DESCRIPTION, ValidationUtils.safeTrim(event.getDescription()));
        values.put(COL_EVENT_EMAIL, ValidationUtils.safeTrim(event.getContactEmail()));
        values.put(COL_EVENT_PHONE, ValidationUtils.safeTrim(event.getContactPhone()));
        return values;
    }

    private ContentValues buildSessionContentValues(Session session) {
        ContentValues values = new ContentValues();
        values.put(COL_SESSION_ID, ValidationUtils.safeTrim(session.getSessionId()));
        values.put(COL_SESSION_EVENT_ID, session.getEventId());
        values.put(COL_SESSION_NAME, ValidationUtils.safeTrim(session.getName()));
        values.put(COL_SESSION_TIME, ValidationUtils.safeTrim(session.getTime()));
        values.put(COL_SESSION_SPEAKER, ValidationUtils.safeTrim(session.getSpeaker()));
        values.put(COL_SESSION_ROOM, ValidationUtils.safeTrim(session.getRoom()));
        values.put(COL_SESSION_TYPE, ValidationUtils.safeTrim(session.getType()));
        values.put(COL_SESSION_DESCRIPTION, ValidationUtils.safeTrim(session.getDescription()));
        return values;
    }

    private Event readEventFromCursor(Cursor cursor) {
        Event event = new Event();
        event.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_EVENT_ID)));
        event.setName(getStringOrEmpty(cursor, COL_EVENT_NAME));
        event.setDate(getStringOrEmpty(cursor, COL_EVENT_DATE));
        event.setLocation(getStringOrEmpty(cursor, COL_EVENT_LOCATION));
        event.setOrganiser(getStringOrEmpty(cursor, COL_EVENT_ORGANISER));
        event.setType(getStringOrEmpty(cursor, COL_EVENT_TYPE));
        event.setStatus(getStringOrEmpty(cursor, COL_EVENT_STATUS));
        event.setDescription(getStringOrEmpty(cursor, COL_EVENT_DESCRIPTION));
        event.setContactEmail(getStringOrEmpty(cursor, COL_EVENT_EMAIL));
        event.setContactPhone(getStringOrEmpty(cursor, COL_EVENT_PHONE));
        return event;
    }

    private Session readSessionFromCursor(Cursor cursor) {
        Session session = new Session();
        session.setSessionId(getStringOrEmpty(cursor, COL_SESSION_ID));
        session.setEventId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_SESSION_EVENT_ID)));
        session.setName(getStringOrEmpty(cursor, COL_SESSION_NAME));
        session.setTime(getStringOrEmpty(cursor, COL_SESSION_TIME));
        session.setSpeaker(getStringOrEmpty(cursor, COL_SESSION_SPEAKER));
        session.setRoom(getStringOrEmpty(cursor, COL_SESSION_ROOM));
        session.setType(getStringOrEmpty(cursor, COL_SESSION_TYPE));
        session.setDescription(getStringOrEmpty(cursor, COL_SESSION_DESCRIPTION));
        return session;
    }

    private static String getStringOrEmpty(Cursor cursor, String columnName) {
        int index = cursor.getColumnIndexOrThrow(columnName);
        if (cursor.isNull(index)) {
            return "";
        }
        String value = cursor.getString(index);
        return value == null ? "" : value;
    }
}
