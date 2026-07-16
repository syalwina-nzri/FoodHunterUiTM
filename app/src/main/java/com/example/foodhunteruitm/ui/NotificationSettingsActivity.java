package com.example.foodhunteruitm.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.foodhunteruitm.R;

public class NotificationSettingsActivity extends AppCompatActivity {

    private static final String PREF_NAME = "NotificationSettings";
    private static final String KEY_CROWD_ALERTS = "crowd_alerts";
    private static final String KEY_NEW_LOCATIONS = "new_locations";
    private static final String KEY_REVIEW_NOTIFICATIONS = "review_notifications";

    // ===== VIEWS =====
    private ImageView ivBack;
    private Switch swCrowdAlerts, swNewLocations, swReviews;

    // ===== SHARED PREFERENCES =====
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_settings);

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        initViews();
        setupListeners();
        loadSettings();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        swCrowdAlerts = findViewById(R.id.swCrowdAlerts);
        swNewLocations = findViewById(R.id.swNewLocations);
        swReviews = findViewById(R.id.swReviews);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());

        // ✅ Crowd Alerts Switch - Save when toggled
        swCrowdAlerts.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting(KEY_CROWD_ALERTS, isChecked);
            Toast.makeText(this, "Crowd alerts: " + (isChecked ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        });

        // ✅ New Locations Switch - Save when toggled
        swNewLocations.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting(KEY_NEW_LOCATIONS, isChecked);
            Toast.makeText(this, "New locations: " + (isChecked ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        });

        // ✅ Review Notifications Switch - Save when toggled
        swReviews.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting(KEY_REVIEW_NOTIFICATIONS, isChecked);
            Toast.makeText(this, "Review notifications: " + (isChecked ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        });
    }

    // ============================================================
    // ✅ LOAD SETTINGS FROM SHARED PREFERENCES
    // ============================================================

    private void loadSettings() {
        // Load saved values, default to false (off) if not found
        boolean crowdAlerts = sharedPreferences.getBoolean(KEY_CROWD_ALERTS, false);
        boolean newLocations = sharedPreferences.getBoolean(KEY_NEW_LOCATIONS, false);
        boolean reviewNotifications = sharedPreferences.getBoolean(KEY_REVIEW_NOTIFICATIONS, false);

        // Set switch states
        swCrowdAlerts.setChecked(crowdAlerts);
        swNewLocations.setChecked(newLocations);
        swReviews.setChecked(reviewNotifications);
    }

    // ============================================================
    // ✅ SAVE SETTINGS TO SHARED PREFERENCES
    // ============================================================

    private void saveSetting(String key, boolean value) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    // ============================================================
    // ✅ GET SETTINGS (for use in other activities)
    // ============================================================

    public static boolean areCrowdAlertsEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_CROWD_ALERTS, false);
    }

    public static boolean areNewLocationsEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_NEW_LOCATIONS, false);
    }

    public static boolean areReviewNotificationsEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_REVIEW_NOTIFICATIONS, false);
    }
}