package com.example.foodhunteruitm.models;

import com.google.firebase.Timestamp;

import java.io.Serializable;

public class Review implements Serializable {
    private String reviewId;
    private String stallId;
    private String userId;
    private String userName;
    private int rating;
    private String comment;
    private String photoUrl;
    private Timestamp timestamp;

    // ===== CONSTRUCTORS =====
    public Review() {
        // Default constructor required for Firestore
    }

    public Review(String stallId, String userId, String userName, int rating, String comment, String photoUrl) {
        this.stallId = stallId;
        this.userId = userId;
        this.userName = userName;
        this.rating = rating;
        this.comment = comment;
        this.photoUrl = photoUrl;
    }

    // ===== GETTERS AND SETTERS =====
    public String getReviewId() { return reviewId; }
    public void setReviewId(String reviewId) { this.reviewId = reviewId; }

    public String getStallId() { return stallId; }
    public void setStallId(String stallId) { this.stallId = stallId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
}