package com.example.foodhunteruitm.models;

import android.util.Log;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class FoodStallItem implements Serializable {
    private static final String TAG = "FoodStallItem";

    private String id;
    private String name;
    private String location;
    private String distance;
    private double distanceInMeters;
    private String price;
    private double rating;
    private int reviewCount;
    private String crowd; // "low", "moderate", "high"
    private String imageUrl;
    private double latitude;
    private double longitude;
    private String openingHours;
    private boolean isOpen;
    private String description;
    private List<String> tags;
    private String addedBy; // User ID who added this stall
    private boolean isUserAdded; // Flag to identify if this is user-added or from Google API

    // ===== CONSTRUCTORS =====
    public FoodStallItem() {
        this.openingHours = "Unknown";
        this.isOpen = false;
        this.distanceInMeters = 0;
        this.latitude = 0;
        this.longitude = 0;
        this.description = "";
        this.tags = new ArrayList<>();
        this.rating = 0;
        this.reviewCount = 0;
        this.isUserAdded = false;
    }

    public FoodStallItem(String id, String name, String location, String distance,
                         String price, double rating, int reviewCount, String crowd) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.distance = distance;
        this.price = price;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.crowd = crowd;
        this.imageUrl = "";
        this.latitude = 0;
        this.longitude = 0;
        this.openingHours = "Unknown";
        this.isOpen = false;
        this.distanceInMeters = 0;
        this.description = "";
        this.tags = new ArrayList<>();
        this.isUserAdded = false;
    }

    public FoodStallItem(String id, String name, String location, String distance,
                         String price, double rating, int reviewCount, String crowd, String imageUrl) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.distance = distance;
        this.price = price;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.crowd = crowd;
        this.imageUrl = imageUrl;
        this.latitude = 0;
        this.longitude = 0;
        this.openingHours = "Unknown";
        this.isOpen = false;
        this.distanceInMeters = 0;
        this.description = "";
        this.tags = new ArrayList<>();
        this.isUserAdded = false;
    }

    public FoodStallItem(String id, String name, String location, String distance,
                         String price, double rating, int reviewCount, String crowd,
                         String imageUrl, String openingHours) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.distance = distance;
        this.price = price;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.crowd = crowd;
        this.imageUrl = imageUrl;
        this.latitude = 0;
        this.longitude = 0;
        this.openingHours = openingHours;
        this.isOpen = checkIsOpen(openingHours);
        this.distanceInMeters = 0;
        this.description = "";
        this.tags = new ArrayList<>();
        this.isUserAdded = false;
    }

    // ===== GETTERS AND SETTERS =====
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getDistance() { return distance; }
    public void setDistance(String distance) { this.distance = distance; }

    public double getDistanceInMeters() { return distanceInMeters; }
    public void setDistanceInMeters(double distanceInMeters) {
        this.distanceInMeters = distanceInMeters;
        if (distanceInMeters < 1000) {
            this.distance = String.format("%.0f m", distanceInMeters);
        } else {
            this.distance = String.format("%.1f km", distanceInMeters / 1000);
        }
    }

    public String getPrice() { return price; }
    public void setPrice(String price) { this.price = price; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public String getCrowd() { return crowd; }
    public void setCrowd(String crowd) { this.crowd = crowd; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getOpeningHours() { return openingHours; }
    public void setOpeningHours(String openingHours) {
        this.openingHours = openingHours;
        this.isOpen = checkIsOpen(openingHours);
    }

    public boolean isOpen() { return isOpen; }
    public void setOpen(boolean open) { isOpen = open; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    public void addTag(String tag) {
        if (this.tags == null) {
            this.tags = new ArrayList<>();
        }
        this.tags.add(tag);
    }

    public String getAddedBy() { return addedBy; }
    public void setAddedBy(String addedBy) { this.addedBy = addedBy; }

    public boolean isUserAdded() { return isUserAdded; }
    public void setUserAdded(boolean userAdded) { isUserAdded = userAdded; }

    // ============================================================
    // OPEN/CLOSED STATUS CHECK
    // ============================================================

    private boolean checkIsOpen(String hours) {
        if (hours == null || hours.isEmpty() || hours.equalsIgnoreCase("Unknown") || hours.equalsIgnoreCase("N/A")) {
            return false;
        }

        String trimmed = hours.trim().toLowerCase();

        if (trimmed.contains("24 hours") || trimmed.contains("24hr") ||
                trimmed.contains("open 24") || trimmed.equals("24/7")) {
            return true;
        }

        try {
            String cleaned = cleanTimeString(trimmed);
            String[] parts = cleaned.split("-");

            if (parts.length >= 2) {
                String openTime = parts[0].trim();
                String closeTime = parts[1].trim();

                Calendar now = Calendar.getInstance();
                int currentHour = now.get(Calendar.HOUR_OF_DAY);
                int currentMinute = now.get(Calendar.MINUTE);

                int[] open = parseTime(openTime);
                int[] close = parseTime(closeTime);

                if (open != null && close != null) {
                    int openHour = open[0];
                    int openMinute = open[1];
                    int closeHour = close[0];
                    int closeMinute = close[1];

                    int currentMinutes = currentHour * 60 + currentMinute;
                    int openMinutes = openHour * 60 + openMinute;
                    int closeMinutes = closeHour * 60 + closeMinute;

                    if (closeMinutes < openMinutes) {
                        closeMinutes += 24 * 60;
                    }

                    return currentMinutes >= openMinutes && currentMinutes <= closeMinutes;
                }
            }
        } catch (Exception e) {
            return false;
        }

        return false;
    }

    private String cleanTimeString(String timeStr) {
        return timeStr
                .replace(" ", " ")
                .replace(" ", " ")
                .replace(" ", " ")
                .replace("\u202F", " ")
                .replace("\u2009", " ")
                .replace("\u00A0", " ")
                .replace("–", "-")
                .replace("—", "-")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private int[] parseTime(String timeStr) {
        try {
            String trimmed = timeStr.trim().toLowerCase();
            boolean isPm = trimmed.contains("pm");
            boolean isAm = trimmed.contains("am");

            String timeOnly = trimmed.replace("am", "").replace("pm", "").trim();
            String[] parts = timeOnly.split(":");

            int hour;
            int minute = 0;

            if (parts.length >= 2) {
                hour = Integer.parseInt(parts[0].trim());
                minute = Integer.parseInt(parts[1].trim());
            } else if (parts.length == 1) {
                hour = Integer.parseInt(parts[0].trim());
                minute = 0;
            } else {
                return null;
            }

            if (isPm && hour != 12) {
                hour += 12;
            }
            if (isAm && hour == 12) {
                hour = 0;
            }

            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                return null;
            }

            return new int[]{hour, minute};
        } catch (Exception e) {
            return null;
        }
    }
}