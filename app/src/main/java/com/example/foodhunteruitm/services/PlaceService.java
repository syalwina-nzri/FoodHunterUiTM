package com.example.foodhunteruitm.services;

import android.content.Context;
import android.location.Location;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.foodhunteruitm.models.FoodStallItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PlaceService {
    private static final String TAG = "PlaceService";
    private final Context context;
    private final RequestQueue requestQueue;

    // ===== REPLACE WITH YOUR ACTUAL API KEY =====
    private static final String API_KEY = "AIzaSyAWhkOu8mKOy9Jd29zqsi-PzYCldESAtpk";

    public interface PlacesCallback {
        void onSuccess(List<FoodStallItem> places);
        void onError(String error);
    }

    public interface PlaceDetailCallback {
        void onSuccess(String openingHours);
        void onError(String error);
    }

    public PlaceService(Context context) {
        this.context = context;
        this.requestQueue = Volley.newRequestQueue(context);
    }

    public void searchNearbyFoodPlaces(double lat, double lng, int radiusMeters, PlacesCallback callback) {
        if (API_KEY == null || API_KEY.isEmpty() || API_KEY.equals("YOUR_ACTUAL_GOOGLE_MAPS_API_KEY")) {
            Log.e(TAG, "❌ API KEY NOT SET!");
            callback.onError("API key not configured.");
            return;
        }

        String url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json" +
                "?location=" + lat + "," + lng +
                "&radius=" + radiusMeters +
                "&type=restaurant" +
                "&key=" + API_KEY;

        Log.d(TAG, "Nearby Search URL: " + url);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        String status = response.optString("status");
                        Log.d(TAG, "API Status: " + status);

                        if (!"OK".equals(status)) {
                            String errorMsg = response.optString("error_message", status);
                            Log.e(TAG, "API Error: " + errorMsg);
                            callback.onError("API Error: " + errorMsg);
                            return;
                        }

                        JSONArray results = response.getJSONArray("results");
                        List<FoodStallItem> stallList = new ArrayList<>();

                        for (int i = 0; i < results.length(); i++) {
                            JSONObject place = results.getJSONObject(i);
                            FoodStallItem stall = parseBasicPlaceInfo(place, lat, lng);
                            if (stall != null) {
                                stallList.add(stall);
                            }
                        }

                        if (stallList.isEmpty()) {
                            callback.onError("No food places found nearby");
                            return;
                        }

                        fetchOperatingHoursForPlaces(stallList, callback);

                    } catch (Exception e) {
                        Log.e(TAG, "Parsing error: " + e.getMessage());
                        callback.onError("Parsing error: " + e.getMessage());
                    }
                },
                error -> {
                    String errorMsg = error.getMessage() != null ? error.getMessage() : "Network error";
                    Log.e(TAG, "Volley error: " + errorMsg);
                    callback.onError("Connection error: " + errorMsg);
                }
        );

        requestQueue.add(request);
    }

    public void searchFoodPlacesByText(String query, double lat, double lng, PlacesCallback callback) {
        if (API_KEY == null || API_KEY.isEmpty() || API_KEY.equals("YOUR_ACTUAL_GOOGLE_MAPS_API_KEY")) {
            callback.onError("API key not configured.");
            return;
        }

        String url = "https://maps.googleapis.com/maps/api/place/textsearch/json" +
                "?query=" + query + " food" +
                "&location=" + lat + "," + lng +
                "&radius=2000" +
                "&type=restaurant" +
                "&key=" + API_KEY;

        Log.d(TAG, "Text Search URL: " + url);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        String status = response.optString("status");
                        if (!"OK".equals(status)) {
                            callback.onError("API Error: " + status);
                            return;
                        }

                        JSONArray results = response.getJSONArray("results");
                        List<FoodStallItem> stallList = new ArrayList<>();

                        for (int i = 0; i < results.length(); i++) {
                            JSONObject place = results.getJSONObject(i);
                            FoodStallItem stall = parseBasicPlaceInfo(place, lat, lng);
                            if (stall != null) {
                                stallList.add(stall);
                            }
                        }

                        fetchOperatingHoursForPlaces(stallList, callback);

                    } catch (Exception e) {
                        Log.e(TAG, "Parsing error: " + e.getMessage());
                        callback.onError("Parsing error: " + e.getMessage());
                    }
                },
                error -> {
                    callback.onError("Connection error: " + error.getMessage());
                }
        );

        requestQueue.add(request);
    }

    private FoodStallItem parseBasicPlaceInfo(JSONObject place, double userLat, double userLng) {
        try {
            FoodStallItem stall = new FoodStallItem();

            stall.setId(place.optString("place_id", "unknown"));
            stall.setName(place.optString("name", "Unknown"));

            String address = place.optString("vicinity", place.optString("formatted_address", "Near Campus"));
            stall.setLocation(address);

            if (place.has("geometry")) {
                JSONObject geometry = place.getJSONObject("geometry");
                if (geometry.has("location")) {
                    JSONObject location = geometry.getJSONObject("location");
                    double placeLat = location.optDouble("lat");
                    double placeLng = location.optDouble("lng");
                    stall.setLatitude(placeLat);
                    stall.setLongitude(placeLng);

                    // ✅ Calculate accurate distance in meters
                    float[] results = new float[1];
                    android.location.Location.distanceBetween(userLat, userLng, placeLat, placeLng, results);
                    double distanceInMeters = results[0];
                    stall.setDistanceInMeters(distanceInMeters);
                } else {
                    stall.setDistance("0.5 km");
                    stall.setDistanceInMeters(500);
                }
            } else {
                stall.setDistance("0.5 km");
                stall.setDistanceInMeters(500);
            }

            stall.setRating(place.optDouble("rating", 4.0));
            stall.setReviewCount(place.optInt("user_ratings_total", 0));
            stall.setCrowd("low");
            stall.setPrice(getPriceString(place.optInt("price_level", -1)));

            if (place.has("photos")) {
                JSONArray photos = place.getJSONArray("photos");
                if (photos.length() > 0) {
                    JSONObject photo = photos.getJSONObject(0);
                    String photoReference = photo.optString("photo_reference");
                    if (!photoReference.isEmpty()) {
                        stall.setImageUrl("https://maps.googleapis.com/maps/api/place/photo" +
                                "?maxwidth=400&photoreference=" + photoReference + "&key=" + API_KEY);
                    }
                }
            }

            stall.setOpeningHours("Unknown");
            return stall;

        } catch (Exception e) {
            Log.e(TAG, "Error parsing place: " + e.getMessage());
            return null;
        }
    }

    private void fetchOperatingHoursForPlaces(List<FoodStallItem> places, PlacesCallback callback) {
        if (places.isEmpty()) {
            callback.onSuccess(places);
            return;
        }

        final int[] completed = {0};
        final int total = places.size();

        for (FoodStallItem stall : places) {
            fetchPlaceDetails(stall, new PlaceDetailCallback() {
                @Override
                public void onSuccess(String openingHours) {
                    stall.setOpeningHours(openingHours);
                    completed[0]++;
                    if (completed[0] == total) {
                        callback.onSuccess(places);
                    }
                }

                @Override
                public void onError(String error) {
                    stall.setOpeningHours("Unknown");
                    completed[0]++;
                    if (completed[0] == total) {
                        callback.onSuccess(places);
                    }
                }
            });
        }
    }

    private void fetchPlaceDetails(FoodStallItem stall, PlaceDetailCallback callback) {
        String url = "https://maps.googleapis.com/maps/api/place/details/json" +
                "?place_id=" + stall.getId() +
                "&fields=opening_hours" +
                "&key=" + API_KEY;

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        String status = response.optString("status");
                        if (!"OK".equals(status)) {
                            callback.onError("API Error: " + status);
                            return;
                        }

                        JSONObject result = response.getJSONObject("result");
                        String hours = "Unknown";

                        if (result.has("opening_hours")) {
                            JSONObject openingHours = result.getJSONObject("opening_hours");
                            if (openingHours.has("weekday_text")) {
                                JSONArray weekdayText = openingHours.getJSONArray("weekday_text");
                                if (weekdayText.length() > 0) {
                                    String today = getTodayDayName();
                                    for (int i = 0; i < weekdayText.length(); i++) {
                                        String line = weekdayText.getString(i);
                                        if (line.startsWith(today)) {
                                            String[] parts = line.split(":", 2);
                                            if (parts.length > 1) {
                                                hours = parts[1].trim();
                                            }
                                            break;
                                        }
                                    }
                                    if (hours.equals("Unknown") && weekdayText.length() > 0) {
                                        String firstDay = weekdayText.getString(0);
                                        String[] parts = firstDay.split(":", 2);
                                        if (parts.length > 1) {
                                            hours = parts[1].trim();
                                        }
                                    }
                                }
                            }
                        }

                        callback.onSuccess(hours);

                    } catch (Exception e) {
                        Log.e(TAG, "Details API error: " + e.getMessage());
                        callback.onError(e.getMessage());
                    }
                },
                error -> {
                    Log.e(TAG, "Details API volley error: " + error.getMessage());
                    callback.onError(error.getMessage());
                }
        );

        requestQueue.add(request);
    }

    private String getTodayDayName() {
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.US);
        return dayFormat.format(new java.util.Date());
    }

    private String getPriceString(int priceLevel) {
        switch (priceLevel) {
            case 0: return "Free";
            case 1: return "RM 1-10";
            case 2: return "RM 10-30";
            case 3: return "RM 30-50";
            case 4: return "RM 50+";
            default: return "RM 3-8";
        }
    }
}