package com.example.foodhunteruitm.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.util.Log;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.Task;

public class LocationManager {
    private static final String TAG = "LocationManager";
    private static LocationManager instance;
    private FusedLocationProviderClient fusedLocationClient;
    private Location currentLocation;
    private Context context;

    public interface LocationCallback {
        void onLocationReceived(Location location);
        void onError(String error);
    }

    private LocationManager(Context context) {
        this.context = context.getApplicationContext();
        this.fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
    }

    public static synchronized LocationManager getInstance(Context context) {
        if (instance == null) {
            instance = new LocationManager(context);
        }
        return instance;
    }

    public void getCurrentLocation(LocationCallback callback) {
        // Check permission
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
            callback.onError("Location permission not granted");
            return;
        }

        Task<Location> locationTask = fusedLocationClient.getLastLocation();
        locationTask.addOnSuccessListener(location -> {
            if (location != null) {
                currentLocation = location;
                callback.onLocationReceived(location);
                Log.d(TAG, "Location: " + location.getLatitude() + ", " + location.getLongitude());
            } else {
                // Fallback to default location
                Location fallback = new Location("fallback");
                fallback.setLatitude(3.0712);
                fallback.setLongitude(101.5378);
                currentLocation = fallback;
                callback.onLocationReceived(fallback);
                Log.d(TAG, "Using fallback location: UiTM Shah Alam");
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Failed to get location: " + e.getMessage());
            Location fallback = new Location("fallback");
            fallback.setLatitude(3.0712);
            fallback.setLongitude(101.5378);
            currentLocation = fallback;
            callback.onLocationReceived(fallback);
        });
    }

    public Location getCurrentLocation() {
        return currentLocation;
    }

    public double getCurrentLatitude() {
        return currentLocation != null ? currentLocation.getLatitude() : 3.0712;
    }

    public double getCurrentLongitude() {
        return currentLocation != null ? currentLocation.getLongitude() : 101.5378;
    }

    public boolean hasLocation() {
        return currentLocation != null;
    }
}