package com.example.foodhunteruitm.utils;

import android.content.Context;
import android.util.Log;

import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.services.PlaceService;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class DataManager {
    private static final String TAG = "DataManager";
    private static DataManager instance;
    private List<FoodStallItem> allStalls;
    private boolean isDataLoaded = false;
    private double currentLat = 3.0712;
    private double currentLng = 101.5378;
    private Context context;

    public interface DataLoadListener {
        void onDataLoaded(List<FoodStallItem> stalls);
        void onError(String error);
    }

    private DataManager(Context context) {
        this.context = context.getApplicationContext();
        allStalls = new ArrayList<>();
    }

    public static synchronized DataManager getInstance(Context context) {
        if (instance == null) {
            instance = new DataManager(context);
        }
        return instance;
    }

    public void loadData(double lat, double lng, DataLoadListener listener) {
        this.currentLat = lat;
        this.currentLng = lng;

        if (isDataLoaded && !allStalls.isEmpty()) {
            Log.d(TAG, "✅ Returning CACHED data - " + allStalls.size() + " stalls");
            listener.onDataLoaded(new ArrayList<>(allStalls));
            return;
        }

        loadAllData(lat, lng, listener);
    }

    public void refreshData(double lat, double lng, DataLoadListener listener) {
        Log.d(TAG, "🔄 REFRESHING data");
        this.currentLat = lat;
        this.currentLng = lng;
        allStalls.clear();
        isDataLoaded = false;
        loadAllData(lat, lng, listener);
    }

    private void loadAllData(double lat, double lng, DataLoadListener listener) {
        PlaceService placeService = new PlaceService(context);
        placeService.searchNearbyFoodPlaces(lat, lng, 2000, new PlaceService.PlacesCallback() {
            @Override
            public void onSuccess(List<FoodStallItem> places) {
                Log.d(TAG, "✅ Places API: " + places.size() + " stalls");
                for (FoodStallItem stall : places) {
                    stall.setUserAdded(false);
                }
                loadUserAddedStalls(lat, lng, places, listener);
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Places API error: " + error);
                loadUserAddedStalls(lat, lng, new ArrayList<>(), listener);
            }
        });
    }

    private void loadUserAddedStalls(double lat, double lng, List<FoodStallItem> apiStalls, DataLoadListener listener) {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();

        firestore.collection("food_stalls")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "✅ Firestore: " + queryDocumentSnapshots.size() + " user-added stalls");

                    // ✅ Build a map of Firestore stalls by ID for quick lookup
                    Map<String, FoodStallItem> firestoreStallMap = new HashMap<>();
                    List<FoodStallItem> firestoreStalls = new ArrayList<>();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            String locationId = document.getId();
                            FoodStallItem stall = new FoodStallItem();

                            // Basic info
                            stall.setId(locationId);
                            stall.setName(document.getString("stallName"));
                            stall.setLocation(document.getString("location"));
                            stall.setPrice(document.getString("priceRange"));
                            stall.setOpeningHours(document.getString("operatingHours"));
                            stall.setDescription(document.getString("description"));
                            stall.setImageUrl(document.getString("imageUrl"));
                            stall.setAddedBy(document.getString("addedBy"));
                            stall.setUserAdded(true);

                            // Coordinates
                            Double latitude = document.getDouble("latitude");
                            Double longitude = document.getDouble("longitude");
                            if (latitude != null && longitude != null) {
                                stall.setLatitude(latitude);
                                stall.setLongitude(longitude);

                                float[] results = new float[1];
                                android.location.Location.distanceBetween(lat, lng, latitude, longitude, results);
                                stall.setDistanceInMeters((double) results[0]);
                            }

                            // ✅ LOAD CROWD LEVEL
                            String crowd = document.getString("crowdLevel");
                            if (crowd != null && !crowd.isEmpty()) {
                                stall.setCrowd(crowd);
                            } else {
                                stall.setCrowd("low");
                            }

                            // Load rating
                            Double ratingFromDoc = document.getDouble("rating");
                            Long reviewCountFromDoc = document.getLong("reviewCount");

                            if (ratingFromDoc != null && ratingFromDoc > 0) {
                                stall.setRating(ratingFromDoc);
                                stall.setReviewCount(reviewCountFromDoc != null ? reviewCountFromDoc.intValue() : 0);
                            } else {
                                stall.setRating(0);
                                stall.setReviewCount(0);
                            }

                            // Tags
                            List<String> tags = (List<String>) document.get("tags");
                            if (tags != null && !tags.isEmpty()) {
                                stall.setTags(tags);
                            } else {
                                List<String> defaultTags = new ArrayList<>();
                                defaultTags.add("Food");
                                defaultTags.add("Campus");
                                stall.setTags(defaultTags);
                            }

                            // ✅ Store in map by ID
                            firestoreStallMap.put(locationId, stall);
                            firestoreStalls.add(stall);

                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing user-added stall: " + e.getMessage());
                        }
                    }

                    // ✅ MERGE: Update API stalls with crowd data from Firestore
                    List<FoodStallItem> mergedStalls = new ArrayList<>();

                    for (FoodStallItem apiStall : apiStalls) {
                        String apiStallId = apiStall.getId();

                        // Check if this API stall exists in Firestore
                        if (firestoreStallMap.containsKey(apiStallId)) {
                            // ✅ MERGE: Take the API stall but update crowd level and rating from Firestore
                            FoodStallItem firestoreStall = firestoreStallMap.get(apiStallId);

                            // Keep API stall's basic info but update crowd level
                            apiStall.setCrowd(firestoreStall.getCrowd());
                            apiStall.setRating(firestoreStall.getRating());
                            apiStall.setReviewCount(firestoreStall.getReviewCount());

                            // If Firestore has a better image URL, use it
                            if (firestoreStall.getImageUrl() != null && !firestoreStall.getImageUrl().isEmpty()) {
                                apiStall.setImageUrl(firestoreStall.getImageUrl());
                            }

                            // Mark as merged (user-added data exists)
                            apiStall.setUserAdded(true);

                            Log.d(TAG, "🔄 Merged crowd level for API stall '" + apiStall.getName() +
                                    "' → " + firestoreStall.getCrowd());

                            // Remove from Firestore list so we don't add it again
                            firestoreStallMap.remove(apiStallId);
                        }

                        mergedStalls.add(apiStall);
                    }

                    // ✅ Add remaining Firestore stalls (user-added stalls not from API)
                    for (FoodStallItem firestoreStall : firestoreStallMap.values()) {
                        mergedStalls.add(firestoreStall);
                        Log.d(TAG, "➕ Added user-added stall: " + firestoreStall.getName());
                    }

                    // ✅ Now load ratings for any stalls that need them
                    // (This is for user-added stalls that don't have ratings in document)
                    List<FoodStallItem> stallsNeedingRating = new ArrayList<>();
                    for (FoodStallItem stall : mergedStalls) {
                        if (stall.getRating() == 0 && stall.isUserAdded()) {
                            stallsNeedingRating.add(stall);
                        }
                    }

                    if (!stallsNeedingRating.isEmpty()) {
                        loadRatingsForStalls(stallsNeedingRating, mergedStalls, listener);
                    } else {
                        allStalls = mergedStalls;
                        isDataLoaded = true;
                        Log.d(TAG, "✅ Total stalls after merging: " + allStalls.size());
                        listener.onDataLoaded(new ArrayList<>(allStalls));
                    }

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load user-added stalls: " + e.getMessage());
                    allStalls = apiStalls;
                    isDataLoaded = true;
                    listener.onDataLoaded(new ArrayList<>(allStalls));
                });
    }

    /**
     * ✅ Load ratings from reviews subcollection for stalls that don't have rating in document
     */
    private void loadRatingsForStalls(List<FoodStallItem> stallsNeedingRating,
                                      List<FoodStallItem> combined,
                                      DataLoadListener listener) {

        if (stallsNeedingRating.isEmpty()) {
            allStalls = combined;
            isDataLoaded = true;
            listener.onDataLoaded(new ArrayList<>(allStalls));
            return;
        }

        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        AtomicInteger processedCount = new AtomicInteger(0);
        int totalToProcess = stallsNeedingRating.size();

        for (FoodStallItem stall : stallsNeedingRating) {
            String stallId = stall.getId();

            firestore.collection("food_stalls")
                    .document(stallId)
                    .collection("reviews")
                    .get()
                    .addOnSuccessListener(reviewSnapshots -> {
                        double totalRating = 0;
                        int reviewCount = 0;

                        for (QueryDocumentSnapshot reviewDoc : reviewSnapshots) {
                            Double rating = reviewDoc.getDouble("rating");
                            if (rating != null) {
                                totalRating += rating;
                                reviewCount++;
                            }
                        }

                        if (reviewCount > 0) {
                            double averageRating = totalRating / reviewCount;
                            stall.setRating(averageRating);
                            stall.setReviewCount(reviewCount);
                            Log.d(TAG, "✅ Stall '" + stall.getName() + "' has " + reviewCount +
                                    " reviews, average rating: " + averageRating);
                            updateStallRatingInFirestore(stallId, averageRating, reviewCount);
                        } else {
                            stall.setRating(0);
                            stall.setReviewCount(0);
                            Log.d(TAG, "⚠️ Stall '" + stall.getName() + "' has no reviews yet");
                        }

                        combined.add(stall);
                        int completed = processedCount.incrementAndGet();

                        if (completed >= totalToProcess) {
                            allStalls = combined;
                            isDataLoaded = true;
                            Log.d(TAG, "✅ All stalls processed! Total: " + allStalls.size());
                            listener.onDataLoaded(new ArrayList<>(allStalls));
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to load reviews for stall: " + stallId);
                        stall.setRating(0);
                        stall.setReviewCount(0);
                        combined.add(stall);

                        int completed = processedCount.incrementAndGet();
                        if (completed >= totalToProcess) {
                            allStalls = combined;
                            isDataLoaded = true;
                            Log.d(TAG, "✅ All stalls processed (with errors)! Total: " + allStalls.size());
                            listener.onDataLoaded(new ArrayList<>(allStalls));
                        }
                    });
        }
    }

    /**
     * ✅ Update stall document with calculated rating
     */
    private void updateStallRatingInFirestore(String stallId, double averageRating, int reviewCount) {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();

        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("rating", averageRating);
        updates.put("reviewCount", reviewCount);

        firestore.collection("food_stalls")
                .document(stallId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Updated stall " + stallId + " with rating: " + averageRating);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update stall rating: " + e.getMessage());
                });
    }

    /**
     * Get cached stalls
     */
    public List<FoodStallItem> getStalls() {
        return new ArrayList<>(allStalls);
    }

    /**
     * Check if data is already loaded
     */
    public boolean isDataLoaded() {
        return isDataLoaded && !allStalls.isEmpty();
    }

    /**
     * Get current location
     */
    public double getCurrentLat() {
        return currentLat;
    }

    public double getCurrentLng() {
        return currentLng;
    }

    /**
     * Update location (without reloading data)
     */
    public void updateLocation(double lat, double lng) {
        this.currentLat = lat;
        this.currentLng = lng;
    }

    /**
     * Clear cached data
     */
    public void clearData() {
        allStalls.clear();
        isDataLoaded = false;
    }
}