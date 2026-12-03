package com.example.adminapp.models;

import java.io.Serializable;

/**
 * Represents a Session belonging to an Event.
 * Linked to Event via eventId foreign key with ON DELETE CASCADE in SQLite.
 */
public class Session implements Serializable {
    private static final long serialVersionUID = 1L;

    private String sessionId;
    private long eventId;
    private String name;
    private String time;
    private String speaker;
    private String room;
    private String type;
    private String description;

    public Session() {
        this.sessionId = "";
        this.name = "";
        this.time = "";
        this.speaker = "";
        this.room = "";
        this.type = "";
        this.description = "";
    }

    public Session(String sessionId, long eventId, String name, String time,
                   String speaker, String room, String type, String description) {
        this.sessionId = safe(sessionId);
        this.eventId = eventId;
        this.name = safe(name);
        this.time = safe(time);
        this.speaker = safe(speaker);
        this.room = safe(room);
        this.type = safe(type);
        this.description = safe(description);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public String getSessionId() {
        return safe(sessionId);
    }

    public void setSessionId(String sessionId) {
        this.sessionId = safe(sessionId);
    }

    public long getEventId() {
        return eventId;
    }

    public void setEventId(long eventId) {
        this.eventId = eventId;
    }

    public String getName() {
        return safe(name);
    }

    public void setName(String name) {
        this.name = safe(name);
    }

    public String getTime() {
        return safe(time);
    }

    public void setTime(String time) {
        this.time = safe(time);
    }

    public String getSpeaker() {
        return safe(speaker);
    }

    public void setSpeaker(String speaker) {
        this.speaker = safe(speaker);
    }

    public String getRoom() {
        return safe(room);
    }

    public void setRoom(String room) {
        this.room = safe(room);
    }

    public String getType() {
        return safe(type);
    }

    public void setType(String type) {
        this.type = safe(type);
    }

    public String getDescription() {
        return safe(description);
    }

    public void setDescription(String description) {
        this.description = safe(description);
    }
}
