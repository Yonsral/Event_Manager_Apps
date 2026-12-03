package com.example.adminapp.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents an Event entity stored locally in SQLite and synchronized with Firebase Realtime Database.
 * Matches the shared JSON schema consumed by the .NET MAUI User App.
 */
public class Event implements Serializable {
    private static final long serialVersionUID = 1L;

    private long id;
    private String name;
    private String date;
    private String location;
    private String organiser;
    private String type;
    private String status;
    private String description;
    private String contactEmail;
    private String contactPhone;
    private int sessionCount;
    private List<Session> sessions;

    public Event() {
        this.name = "";
        this.date = "";
        this.location = "";
        this.organiser = "";
        this.type = "";
        this.status = "";
        this.description = "";
        this.contactEmail = "";
        this.contactPhone = "";
        this.sessions = new ArrayList<>();
    }

    public Event(long id, String name, String date, String location, String organiser,
                 String type, String status, String description,
                 String contactEmail, String contactPhone) {
        this.id = id;
        this.name = safe(name);
        this.date = safe(date);
        this.location = safe(location);
        this.organiser = safe(organiser);
        this.type = safe(type);
        this.status = safe(status);
        this.description = safe(description);
        this.contactEmail = safe(contactEmail);
        this.contactPhone = safe(contactPhone);
        this.sessions = new ArrayList<>();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return safe(name);
    }

    public void setName(String name) {
        this.name = safe(name);
    }

    public String getDate() {
        return safe(date);
    }

    public void setDate(String date) {
        this.date = safe(date);
    }

    public String getLocation() {
        return safe(location);
    }

    public void setLocation(String location) {
        this.location = safe(location);
    }

    public String getOrganiser() {
        return safe(organiser);
    }

    public void setOrganiser(String organiser) {
        this.organiser = safe(organiser);
    }

    public String getType() {
        return safe(type);
    }

    public void setType(String type) {
        this.type = safe(type);
    }

    public String getStatus() {
        return safe(status);
    }

    public void setStatus(String status) {
        this.status = safe(status);
    }

    public String getDescription() {
        return safe(description);
    }

    public void setDescription(String description) {
        this.description = safe(description);
    }

    public String getContactEmail() {
        return safe(contactEmail);
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = safe(contactEmail);
    }

    public String getContactPhone() {
        return safe(contactPhone);
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = safe(contactPhone);
    }

    public int getSessionCount() {
        return sessionCount;
    }

    public void setSessionCount(int sessionCount) {
        this.sessionCount = Math.max(0, sessionCount);
    }

    public List<Session> getSessions() {
        if (sessions == null) {
            sessions = new ArrayList<>();
        }
        return sessions;
    }

    public void setSessions(List<Session> sessions) {
        this.sessions = sessions != null ? sessions : new ArrayList<>();
        this.sessionCount = this.sessions.size();
    }
}
