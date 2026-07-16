package com.example.foodhunteruitm.models;

import java.io.Serializable;

public class ReviewItem implements Serializable {
    private String id;
    private String stallId;
    private String userId;
    private String name;
    private String initials;
    private String text;
    private String time;
    private int rating;
    private String photo;

    // ===== CONSTRUCTORS =====
    public ReviewItem() {}

    public ReviewItem(String id, String stallId, String userId, String name,
                      String initials, String text, String time, int rating, String photo) {
        this.id = id;
        this.stallId = stallId;
        this.userId = userId;
        this.name = name;
        this.initials = initials;
        this.text = text;
        this.time = time;
        this.rating = rating;
        this.photo = photo;
    }

    // ===== GETTERS AND SETTERS =====
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStallId() { return stallId; }
    public void setStallId(String stallId) { this.stallId = stallId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getInitials() { return initials; }
    public void setInitials(String initials) { this.initials = initials; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
}