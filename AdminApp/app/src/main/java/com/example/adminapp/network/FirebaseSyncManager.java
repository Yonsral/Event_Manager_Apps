package com.example.adminapp.network;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;

import com.example.adminapp.database.DatabaseHelper;
import com.example.adminapp.models.Event;
import com.example.adminapp.models.Session;
import com.example.adminapp.utils.Constants;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Handles full synchronization of local SQLite Events & Sessions to Firebase Realtime Database
 * via REST API (HTTP PUT) on a background ExecutorService thread.
 */
public class FirebaseSyncManager {

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 15000;

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /**
     * Callback invoked on the main thread when a sync operation finishes.
     */
    public interface SyncCallback {
        void onSyncSuccess(int eventCount, int sessionCount);

        void onSyncError(String errorMessage);
    }

    /**
     * Checks whether the device currently has an active network connection capable of internet access.
     */
    public static boolean isNetworkAvailable(Context context) {
        if (context == null) {
            return false;
        }
        ConnectivityManager cm = (ConnectivityManager)
                context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network activeNetwork = cm.getActiveNetwork();
        if (activeNetwork == null) {
            return false;
        }
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(activeNetwork);
        if (capabilities == null) {
            return false;
        }
        boolean hasInternetCapability =
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        boolean hasTransport =
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        return hasInternetCapability && hasTransport;
    }

    /**
     * Uploads the complete local snapshot of all Events and their nested Sessions to
     * Firebase Realtime Database using HTTP PUT on <FIREBASE_BASE_URL>events.json.
     * Using PUT overwrites the entire /events node so local edits and deletions are
     * accurately reflected in the cloud.
     */
    public void syncAllEventsToCloud(Context context, SyncCallback callback) {
        if (!isNetworkAvailable(context)) {
            if (callback != null) {
                mainHandler.post(() -> callback.onSyncError(
                        "No internet connection. Please connect to Wi-Fi or mobile data and try again."
                ));
            }
            return;
        }

        final Context appContext = context.getApplicationContext();
        executorService.execute(() -> {
            HttpURLConnection connection = null;
            try {
                DatabaseHelper dbHelper = DatabaseHelper.getInstance(appContext);
                List<Event> events = dbHelper.getAllEventsWithSessions();

                int totalSessions = 0;
                for (Event event : events) {
                    totalSessions += event.getSessions().size();
                }

                String jsonPayload = buildFirebasePayload(events);
                URL url = new URL(Constants.getEventsEndpoint());
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("PUT");
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                connection.setRequestProperty("Accept", "application/json");

                byte[] payloadBytes = jsonPayload.getBytes(StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(payloadBytes.length);
                try (OutputStream os = connection.getOutputStream()) {
                    os.write(payloadBytes);
                    os.flush();
                }

                int responseCode = connection.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    final int syncedEvents = events.size();
                    final int syncedSessions = totalSessions;
                    if (callback != null) {
                        mainHandler.post(() -> callback.onSyncSuccess(syncedEvents, syncedSessions));
                    }
                } else {
                    String errorBody = readStream(connection.getErrorStream());
                    String message = "Firebase returned HTTP " + responseCode
                            + (errorBody.isEmpty() ? "" : ": " + errorBody);
                    if (callback != null) {
                        mainHandler.post(() -> callback.onSyncError(message));
                    }
                }
            } catch (IOException | JSONException e) {
                String message = "Cloud sync failed: " + (e.getMessage() != null
                        ? e.getMessage()
                        : e.getClass().getSimpleName());
                if (callback != null) {
                    mainHandler.post(() -> callback.onSyncError(message));
                }
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    /**
     * Serializes all Events and their nested Sessions into the shared JSON map structure
     * keyed by "event_<id>" expected by the .NET MAUI User App.
     */
    public static String buildFirebasePayload(List<Event> events) throws JSONException {
        JSONObject rootMap = new JSONObject();
        if (events != null) {
            for (Event event : events) {
                JSONObject eventJson = new JSONObject();
                eventJson.put("id", event.getId());
                eventJson.put("name", event.getName());
                eventJson.put("date", event.getDate());
                eventJson.put("location", event.getLocation());
                eventJson.put("organiser", event.getOrganiser());
                eventJson.put("type", event.getType());
                eventJson.put("status", event.getStatus());
                eventJson.put("description", event.getDescription());
                eventJson.put("contactEmail", event.getContactEmail());
                eventJson.put("contactPhone", event.getContactPhone());

                JSONArray sessionsArray = new JSONArray();
                for (Session session : event.getSessions()) {
                    JSONObject sessionJson = new JSONObject();
                    sessionJson.put("sessionId", session.getSessionId());
                    sessionJson.put("eventId", session.getEventId());
                    sessionJson.put("name", session.getName());
                    sessionJson.put("time", session.getTime());
                    sessionJson.put("speaker", session.getSpeaker());
                    sessionJson.put("room", session.getRoom());
                    sessionJson.put("type", session.getType());
                    sessionJson.put("description", session.getDescription());
                    sessionsArray.put(sessionJson);
                }
                eventJson.put("sessions", sessionsArray);

                rootMap.put("event_" + event.getId(), eventJson);
            }
        }
        return rootMap.toString();
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString().trim();
    }
}
