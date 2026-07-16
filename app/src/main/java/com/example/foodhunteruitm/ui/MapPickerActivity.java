package com.example.foodhunteruitm.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.foodhunteruitm.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

public class MapPickerActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap googleMap;
    private Marker selectedMarker;
    private LatLng selectedLocation;
    private boolean locationSelected = false;

    private TextView tvInstruction;
    private Button btnConfirm;
    private ImageView ivBack;

    // UiTM Shah Alam coordinates (default center)
    private static final double DEFAULT_LAT = 3.0712;
    private static final double DEFAULT_LNG = 101.5378;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_picker);

        initViews();
        setupListeners();

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void initViews() {
        tvInstruction = findViewById(R.id.tvInstruction);
        btnConfirm = findViewById(R.id.btnConfirm);
        ivBack = findViewById(R.id.ivBack);

        btnConfirm.setEnabled(false);
        btnConfirm.setAlpha(0.5f);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());

        btnConfirm.setOnClickListener(v -> {
            if (locationSelected && selectedLocation != null) {
                Intent resultIntent = new Intent();
                resultIntent.putExtra("latitude", selectedLocation.latitude);
                resultIntent.putExtra("longitude", selectedLocation.longitude);
                setResult(RESULT_OK, resultIntent);
                finish();
            } else {
                Toast.makeText(this, "Please tap on the map to select a location", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;

        // Enable zoom controls
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);

        // Move camera to UiTM Shah Alam
        LatLng uitm = new LatLng(DEFAULT_LAT, DEFAULT_LNG);
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(uitm, 15f));

        // Add a temporary marker at default location
        selectedLocation = new LatLng(DEFAULT_LAT, DEFAULT_LNG);
        selectedMarker = googleMap.addMarker(new MarkerOptions()
                .position(selectedLocation)
                .title("Drop a pin here")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

        // Set map click listener
        googleMap.setOnMapClickListener(new GoogleMap.OnMapClickListener() {
            @Override
            public void onMapClick(LatLng latLng) {
                // Remove old marker if exists
                if (selectedMarker != null) {
                    selectedMarker.remove();
                }

                // Add new marker at clicked location
                selectedLocation = latLng;
                selectedMarker = googleMap.addMarker(new MarkerOptions()
                        .position(latLng)
                        .title("📍 Selected Location")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

                // Move camera to the clicked location with animation
                googleMap.animateCamera(CameraUpdateFactory.newLatLng(latLng));

                // Update UI
                locationSelected = true;
                tvInstruction.setText("📍 Location selected! Tap 'Confirm' to save.");
                tvInstruction.setTextColor(ContextCompat.getColor(MapPickerActivity.this, android.R.color.holo_green_dark));
                btnConfirm.setEnabled(true);
                btnConfirm.setAlpha(1.0f);
            }
        });

        // Also allow long press for more precision
        googleMap.setOnMapLongClickListener(new GoogleMap.OnMapLongClickListener() {
            @Override
            public void onMapLongClick(LatLng latLng) {
                // Same as click
                if (selectedMarker != null) {
                    selectedMarker.remove();
                }

                selectedLocation = latLng;
                selectedMarker = googleMap.addMarker(new MarkerOptions()
                        .position(latLng)
                        .title("📍 Selected Location")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

                googleMap.animateCamera(CameraUpdateFactory.newLatLng(latLng));

                locationSelected = true;
                tvInstruction.setText("📍 Location selected! Tap 'Confirm' to save.");
                tvInstruction.setTextColor(ContextCompat.getColor(MapPickerActivity.this, android.R.color.holo_green_dark));
                btnConfirm.setEnabled(true);
                btnConfirm.setAlpha(1.0f);
            }
        });
    }
}