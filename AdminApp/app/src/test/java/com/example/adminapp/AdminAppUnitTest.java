package com.example.adminapp;

import com.example.adminapp.models.Event;
import com.example.adminapp.models.Session;
import com.example.adminapp.utils.Constants;
import com.example.adminapp.utils.ScheduleExportUtils;
import com.example.adminapp.utils.ValidationUtils;

import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * JVM unit tests for validation rules, schedule formatting, and Firebase endpoint constants.
 */
public class AdminAppUnitTest {

    @Test
    public void testDateValidation() {
        assertTrue(ValidationUtils.isValidDate("25/12/2026"));
        assertTrue(ValidationUtils.isValidDate("29/02/2024")); // Leap year
        assertFalse(ValidationUtils.isValidDate("29/02/2026")); // Non-leap year
        assertFalse(ValidationUtils.isValidDate("31/04/2026")); // April has 30 days
        assertFalse(ValidationUtils.isValidDate("2026-12-25")); // Wrong format
        assertFalse(ValidationUtils.isValidDate(""));
        assertFalse(ValidationUtils.isValidDate(null));
    }

    @Test
    public void testOptionalEmailValidation() {
        assertTrue(ValidationUtils.isValidOptionalEmail(""));
        assertTrue(ValidationUtils.isValidOptionalEmail(null));
        assertTrue(ValidationUtils.isValidOptionalEmail("admin@gre.ac.uk"));
        assertFalse(ValidationUtils.isValidOptionalEmail("not-an-email"));
        assertFalse(ValidationUtils.isValidOptionalEmail("admin@"));
    }

    @Test
    public void testOptionalPhoneValidation() {
        assertTrue(ValidationUtils.isValidOptionalPhone(""));
        assertTrue(ValidationUtils.isValidOptionalPhone(null));
        assertTrue(ValidationUtils.isValidOptionalPhone("0123456789"));
        assertTrue(ValidationUtils.isValidOptionalPhone("+44 20 8331 8000"));
        assertFalse(ValidationUtils.isValidOptionalPhone("123")); // Too short
        assertFalse(ValidationUtils.isValidOptionalPhone("abc-1234567")); // Invalid chars
    }

    @Test
    public void testSessionTimeValidation() {
        assertTrue(ValidationUtils.isValidSessionTime("09:00 - 10:30"));
        assertTrue(ValidationUtils.isValidSessionTime("14:00"));
        assertFalse(ValidationUtils.isValidSessionTime("10:30 - 09:00")); // End before start
        assertFalse(ValidationUtils.isValidSessionTime("09:00 - 09:00")); // Equal
        assertFalse(ValidationUtils.isValidSessionTime("25:00 - 26:00")); // Invalid hour
        assertFalse(ValidationUtils.isValidSessionTime(""));
    }

    @Test
    public void testScheduleExportFormatting() {
        Event event = new Event(1, "Tech Summit 2026", "25/12/2026", "Hall A",
                "Greenwich CS", "Conference", "Upcoming",
                "Annual tech event", "admin@gre.ac.uk", "0123456789");
        Session session = new Session("SES-1001", 1, "AI Keynote", "09:00 - 10:30",
                "Dr. Tuan", "Room 101", "Keynote", "Opening, welcome talk");

        String text = ScheduleExportUtils.formatAsTextSchedule(
                event, Collections.singletonList(session));
        assertTrue(text.contains("Tech Summit 2026"));
        assertTrue(text.contains("SES-1001"));
        assertTrue(text.contains("AI Keynote"));

        String csv = ScheduleExportUtils.formatAsCsvSchedule(
                event, Collections.singletonList(session));
        assertTrue(csv.contains("Event ID,Event Name"));
        assertTrue(csv.contains("\"Opening, welcome talk\""));
    }

    @Test
    public void testFirebaseEndpointFormatting() {
        String endpoint = Constants.getEventsEndpoint();
        assertTrue(endpoint.startsWith("https://"));
        assertTrue(endpoint.endsWith("/events.json"));
    }
}
