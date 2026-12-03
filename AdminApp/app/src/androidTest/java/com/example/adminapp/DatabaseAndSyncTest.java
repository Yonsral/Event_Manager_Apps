package com.example.adminapp;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.adminapp.database.DatabaseHelper;
import com.example.adminapp.models.Event;
import com.example.adminapp.models.Session;
import com.example.adminapp.network.FirebaseSyncManager;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Instrumented tests verifying SQLite foreign key cascade delete, duplicate event guard,
 * basic/advanced search queries, and shared Firebase JSON schema serialization.
 */
@RunWith(AndroidJUnit4.class)
public class DatabaseAndSyncTest {

    private DatabaseHelper dbHelper;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        dbHelper = DatabaseHelper.getInstance(context);
        // Clean existing rows before each test
        for (Event e : dbHelper.queryEvents(null, null, null)) {
            dbHelper.deleteEvent(e.getId());
        }
    }

    @Test
    public void testCascadeDeleteAndSearchAndPayload() throws Exception {
        Event event = new Event(0, "Tech Summit 2026", "25/12/2026", "Hall A",
                "Greenwich CS", "Conference", "Upcoming",
                "Annual tech event", "admin@gre.ac.uk", "0123456789");
        long eventId = dbHelper.insertEvent(event);
        assertTrue(eventId > 0);

        // Duplicate prevention check
        assertTrue(dbHelper.isDuplicateEvent("tech summit 2026", "25/12/2026", -1L));
        assertFalse(dbHelper.isDuplicateEvent("tech summit 2026", "25/12/2026", eventId));

        Session session = new Session("SES-1001", eventId, "AI Keynote", "09:00 - 10:30",
                "Dr. Tuan", "Room 101", "Keynote", "Opening talk");
        assertTrue(dbHelper.insertSession(session));

        // Verify session count and search
        List<Event> basicResults = dbHelper.queryEvents("Tech", null, null);
        assertEquals(1, basicResults.size());
        assertEquals(1, basicResults.get(0).getSessionCount());

        List<Event> advResults = dbHelper.queryEvents(null, "25/12/2026", "Greenwich");
        assertEquals(1, advResults.size());

        // Verify Firebase JSON schema matches .NET MAUI specification
        String json = FirebaseSyncManager.buildFirebasePayload(dbHelper.getAllEventsWithSessions());
        JSONObject root = new JSONObject(json);
        JSONObject eventJson = root.getJSONObject("event_" + eventId);
        assertEquals("Tech Summit 2026", eventJson.getString("name"));
        assertEquals("SES-1001", eventJson.getJSONArray("sessions")
                .getJSONObject(0).getString("sessionId"));

        // Verify ON DELETE CASCADE removes child sessions
        assertEquals(1, dbHelper.deleteEvent(eventId));
        assertEquals(0, dbHelper.getSessionCountForEvent(eventId));
        assertNotNull(dbHelper.getSessionsForEvent(eventId));
        assertTrue(dbHelper.getSessionsForEvent(eventId).isEmpty());
    }
}
