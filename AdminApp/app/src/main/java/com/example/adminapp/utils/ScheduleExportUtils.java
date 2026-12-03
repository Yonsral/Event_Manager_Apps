package com.example.adminapp.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.core.content.FileProvider;

import com.example.adminapp.models.Event;
import com.example.adminapp.models.Session;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Formats an Event and its linked Sessions into clean text or CSV schedules,
 * and provides helpers to share via Android Intent.ACTION_SEND or save to Downloads.
 */
public final class ScheduleExportUtils {

    private ScheduleExportUtils() {
        // Prevent instantiation
    }

    /**
     * Formats an Event and its Sessions as a readable plain-text schedule.
     */
    public static String formatAsTextSchedule(Event event, List<Session> sessions) {
        if (event == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("EVENT SCHEDULE: ").append(event.getName()).append('\n');
        sb.append("========================================\n");
        sb.append("Date: ").append(event.getDate()).append('\n');
        sb.append("Location: ").append(event.getLocation()).append('\n');
        sb.append("Organiser: ").append(event.getOrganiser()).append('\n');
        sb.append("Type: ").append(event.getType())
                .append(" | Status: ").append(event.getStatus()).append('\n');

        if (ValidationUtils.isNotBlank(event.getContactEmail())) {
            sb.append("Email: ").append(event.getContactEmail()).append('\n');
        }
        if (ValidationUtils.isNotBlank(event.getContactPhone())) {
            sb.append("Phone: ").append(event.getContactPhone()).append('\n');
        }
        if (ValidationUtils.isNotBlank(event.getDescription())) {
            sb.append("Description: ").append(event.getDescription()).append('\n');
        }

        sb.append("\n--- SESSIONS (").append(sessions == null ? 0 : sessions.size()).append(") ---\n");
        if (sessions == null || sessions.isEmpty()) {
            sb.append("No sessions scheduled yet.\n");
        } else {
            for (int i = 0; i < sessions.size(); i++) {
                Session s = sessions.get(i);
                sb.append('\n')
                        .append(i + 1).append(". ")
                        .append(s.getName())
                        .append(" [").append(s.getSessionId()).append("]\n");
                sb.append("   Time: ").append(s.getTime())
                        .append(" | Type: ").append(s.getType()).append('\n');
                if (ValidationUtils.isNotBlank(s.getSpeaker())) {
                    sb.append("   Speaker: ").append(s.getSpeaker()).append('\n');
                }
                if (ValidationUtils.isNotBlank(s.getRoom())) {
                    sb.append("   Room: ").append(s.getRoom()).append('\n');
                }
                if (ValidationUtils.isNotBlank(s.getDescription())) {
                    sb.append("   Notes: ").append(s.getDescription()).append('\n');
                }
            }
        }
        return sb.toString();
    }

    /**
     * Formats an Event and its Sessions into a valid RFC-4180 CSV schedule.
     */
    public static String formatAsCsvSchedule(Event event, List<Session> sessions) {
        if (event == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Event ID,Event Name,Event Date,Event Location,Organiser,Event Type,Event Status,")
                .append("Session ID,Session Name,Time,Session Type,Speaker,Room,Session Description\n");

        if (sessions == null || sessions.isEmpty()) {
            sb.append(event.getId()).append(',')
                    .append(csvEscape(event.getName())).append(',')
                    .append(csvEscape(event.getDate())).append(',')
                    .append(csvEscape(event.getLocation())).append(',')
                    .append(csvEscape(event.getOrganiser())).append(',')
                    .append(csvEscape(event.getType())).append(',')
                    .append(csvEscape(event.getStatus())).append(',')
                    .append(",,,,,,\n");
        } else {
            for (Session s : sessions) {
                sb.append(event.getId()).append(',')
                        .append(csvEscape(event.getName())).append(',')
                        .append(csvEscape(event.getDate())).append(',')
                        .append(csvEscape(event.getLocation())).append(',')
                        .append(csvEscape(event.getOrganiser())).append(',')
                        .append(csvEscape(event.getType())).append(',')
                        .append(csvEscape(event.getStatus())).append(',')
                        .append(csvEscape(s.getSessionId())).append(',')
                        .append(csvEscape(s.getName())).append(',')
                        .append(csvEscape(s.getTime())).append(',')
                        .append(csvEscape(s.getType())).append(',')
                        .append(csvEscape(s.getSpeaker())).append(',')
                        .append(csvEscape(s.getRoom())).append(',')
                        .append(csvEscape(s.getDescription())).append('\n');
            }
        }
        return sb.toString();
    }

    /**
     * Escapes a single CSV field according to RFC 4180.
     */
    public static String csvEscape(String value) {
        String safe = value == null ? "" : value;
        boolean mustQuote = safe.contains(",") || safe.contains("\"")
                || safe.contains("\n") || safe.contains("\r");
        if (!mustQuote) {
            return safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    /**
     * Builds a safe filename for the exported schedule CSV.
     */
    public static String buildCsvFileName(Event event) {
        String rawName = event == null ? "event" : event.getName();
        String sanitized = rawName.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (sanitized.isEmpty()) {
            sanitized = "event";
        }
        return sanitized + "_schedule.csv";
    }

    /**
     * Launches Android's share sheet with the formatted text schedule.
     */
    public static void shareTextSchedule(Context context, Event event, List<Session> sessions) {
        String text = formatAsTextSchedule(event, sessions);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, event.getName() + " - Schedule");
        shareIntent.putExtra(Intent.EXTRA_TEXT, text);
        context.startActivity(Intent.createChooser(shareIntent, "Share Event Schedule"));
    }

    /**
     * Writes the CSV schedule to app cache and launches Android's share sheet via FileProvider.
     */
    public static void shareCsvSchedule(Context context, Event event, List<Session> sessions)
            throws IOException {
        File exportDir = new File(context.getCacheDir(), "exports");
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            throw new IOException("Unable to create export directory.");
        }
        File csvFile = new File(exportDir, buildCsvFileName(event));
        String csvContent = formatAsCsvSchedule(event, sessions);
        try (FileOutputStream fos = new FileOutputStream(csvFile)) {
            fos.write(csvContent.getBytes(StandardCharsets.UTF_8));
        }

        Uri contentUri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                csvFile
        );
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/csv");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, event.getName() + " - Schedule CSV");
        shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(shareIntent, "Share CSV Schedule"));
    }

    /**
     * Saves the CSV schedule into the device's Downloads folder.
     * Uses MediaStore on Android 10+ (API 29+) with zero extra permissions.
     *
     * @return The saved filename on success.
     */
    @SuppressWarnings("deprecation")
    public static String saveCsvToDownloads(Context context, Event event, List<Session> sessions)
            throws IOException {
        String fileName = buildCsvFileName(event);
        String csvContent = formatAsCsvSchedule(event, sessions);
        byte[] bytes = csvContent.getBytes(StandardCharsets.UTF_8);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

            ContentResolver resolver = context.getContentResolver();
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("Failed to create file in Downloads.");
            }
            try (OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) {
                    throw new IOException("Unable to open Downloads output stream.");
                }
                out.write(bytes);
            }
            return fileName;
        } else {
            File downloadsDir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
            if (!downloadsDir.exists() && !downloadsDir.mkdirs()) {
                throw new IOException("Downloads directory is unavailable.");
            }
            File dest = new File(downloadsDir, fileName);
            try (FileOutputStream fos = new FileOutputStream(dest)) {
                fos.write(bytes);
            }
            return dest.getName();
        }
    }
}
