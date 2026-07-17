package com.example.foodhunteruitm.models;

import java.util.Date;

public class NotificationItem {
    private String id;
    private String title;
    private String type; // "crowd", "location", "review"
    private String time; // formatted time string for display
    private Date timestamp; // actual timestamp for sorting
    private boolean isRead;

    public NotificationItem() {
        // Default constructor required for Firestore
    }

    public NotificationItem(String id, String title, String type, String time, Date timestamp, boolean isRead) {
        this.id = id;
        this.title = title;
        this.type = type;
        this.time = time;
        this.timestamp = timestamp;
        this.isRead = isRead;
    }

    // ===== GETTERS AND SETTERS =====
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }
}