package com.example.foodhunteruitm.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.utils.DataManager;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "MapFragment";

    // ===== VIEWS =====
    private GoogleMap googleMap;
    private LinearLayout bottomSheet;
    private ImageView ivStallImage;
    private TextView tvStallName, tvStallLocation, tvStallRating, tvStallCrowd;
    private ImageView ivCloseBottomSheet, ivRecenter;
    private Button btnViewDetails, btnNavigate;

    // ===== DATA =====
    private List<FoodStallItem> foodPlaces;
    private FoodStallItem selectedStall;
    private Map<Marker, FoodStallItem> markerMap;

    // ===== SERVICES =====
    private DataManager dataManager;

    // ===== CONSTANTS =====
    private static final double UITM_LAT = 3.0712;
    private static final double UITM_LNG = 101.5378;
    private static final float DEFAULT_ZOOM = 15.0f;
    private double currentLat = UITM_LAT;
    private double currentLng = UITM_LNG;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_map, container, false);

        initViews(view);
        dataManager = DataManager.getInstance(requireContext());

        setupListeners();

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        return view;
    }

    private void initViews(View view) {
        bottomSheet = view.findViewById(R.id.bottomSheet);
        ivStallImage = view.findViewById(R.id.ivStallImage);
        tvStallName = view.findViewById(R.id.tvStallName);
        tvStallLocation = view.findViewById(R.id.tvStallLocation);
        tvStallRating = view.findViewById(R.id.tvStallRating);
        tvStallCrowd = view.findViewById(R.id.tvStallCrowd);
        ivCloseBottomSheet = view.findViewById(R.id.ivCloseBottomSheet);
        ivRecenter = view.findViewById(R.id.ivRecenter);
        btnViewDetails = view.findViewById(R.id.btnViewDetails);
        btnNavigate = view.findViewById(R.id.btnNavigate);

        bottomSheet.setVisibility(View.GONE);
    }

    private void setupListeners() {
        ivCloseBottomSheet.setOnClickListener(v -> closeBottomSheet());

        ivRecenter.setOnClickListener(v -> {
            if (googleMap != null) {
                LatLng uitm = new LatLng(UITM_LAT, UITM_LNG);
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(uitm, DEFAULT_ZOOM));
                loadPlacesFromDataManager();
            }
            Toast.makeText(getContext(), "Loading nearby food places...", Toast.LENGTH_SHORT).show();
        });

        btnViewDetails.setOnClickListener(v -> {
            if (selectedStall != null) {
                Intent intent = new Intent(getActivity(), StallDetailActivity.class);
                intent.putExtra("stall", selectedStall);
                startActivity(intent);
            } else {
                Toast.makeText(getContext(), "No stall selected", Toast.LENGTH_SHORT).show();
            }
        });

        btnNavigate.setOnClickListener(v -> {
            if (selectedStall != null) {
                openGoogleMapsNavigation(selectedStall);
            } else {
                Toast.makeText(getContext(), "No stall selected", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ============================================================
    // LOAD PLACES FROM DATAMANAGER
    // ============================================================

    private void loadPlacesFromDataManager() {
        if (dataManager.isDataLoaded()) {
            Log.d(TAG, "✅ Using CACHED data from DataManager");
            foodPlaces = dataManager.getStalls();
            addPlacesToMap(foodPlaces);
            Toast.makeText(getContext(), "Found " + foodPlaces.size() + " food places", Toast.LENGTH_SHORT).show();
        } else {
            Log.d(TAG, "⏳ Waiting for data to load...");
            dataManager.loadData(currentLat, currentLng, new DataManager.DataLoadListener() {
                @Override
                public void onDataLoaded(List<FoodStallItem> stalls) {
                    foodPlaces = stalls;
                    addPlacesToMap(foodPlaces);
                    Toast.makeText(getContext(), "Found " + foodPlaces.size() + " food places", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String error) {
                    Log.e(TAG, "Error loading data: " + error);
                    Toast.makeText(getContext(), "Error loading data", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    // ============================================================
    // MAP READY
    // ============================================================

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;

        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setMapToolbarEnabled(true);

        LatLng uitm = new LatLng(UITM_LAT, UITM_LNG);
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(uitm, DEFAULT_ZOOM));

        loadPlacesFromDataManager();
    }

    // ============================================================
    // ADD MARKERS
    // ============================================================

    private void addPlacesToMap(List<FoodStallItem> places) {
        if (googleMap == null) return;

        googleMap.clear();
        markerMap = new HashMap<>();

        if (places == null || places.isEmpty()) {
            Log.w(TAG, "No places to display");
            Toast.makeText(getContext(), "No places to display", Toast.LENGTH_SHORT).show();
            return;
        }

        int validMarkers = 0;

        for (FoodStallItem stall : places) {
            double lat = stall.getLatitude();
            double lng = stall.getLongitude();

            if (lat != 0 && lng != 0) {
                LatLng position = new LatLng(lat, lng);
                float color = getMarkerColor(stall.getCrowd());

                String crowdEmoji = getCrowdEmoji(stall.getCrowd());
                String snippet = stall.getLocation() + " " + crowdEmoji;

                Marker marker = googleMap.addMarker(new MarkerOptions()
                        .position(position)
                        .title(stall.getName())
                        .snippet(snippet)
                        .icon(BitmapDescriptorFactory.defaultMarker(color)));

                markerMap.put(marker, stall);
                validMarkers++;
            } else {
                Log.w(TAG, "No valid coordinates for: " + stall.getName());
            }
        }

        Log.d(TAG, "Added " + validMarkers + " markers with real coordinates");

        if (validMarkers == 0) {
            Toast.makeText(getContext(), "No valid coordinates found for any stall", Toast.LENGTH_SHORT).show();
        }

        googleMap.setOnMarkerClickListener(marker -> {
            FoodStallItem stall = markerMap.get(marker);
            if (stall != null) {
                showBottomSheet(stall);
            }
            return true;
        });
    }

    private float getMarkerColor(String crowd) {
        if ("low".equals(crowd)) {
            return BitmapDescriptorFactory.HUE_GREEN;
        } else if ("moderate".equals(crowd)) {
            return BitmapDescriptorFactory.HUE_YELLOW;
        } else if ("high".equals(crowd)) {
            return BitmapDescriptorFactory.HUE_RED;
        }
        return BitmapDescriptorFactory.HUE_BLUE;
    }

    private String getCrowdEmoji(String crowd) {
        if ("low".equals(crowd)) {
            return "😊";
        } else if ("moderate".equals(crowd)) {
            return "😐";
        } else if ("high".equals(crowd)) {
            return "😰";
        }
        return "📍";
    }

    // ============================================================
    // GOOGLE MAPS NAVIGATION
    // ============================================================

    private void openGoogleMapsNavigation(FoodStallItem stall) {
        try {
            double lat = stall.getLatitude();
            double lng = stall.getLongitude();

            if (lat != 0 && lng != 0) {
                Uri gmmIntentUri = Uri.parse("google.navigation:q=" + lat + "," + lng);
                Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
                mapIntent.setPackage("com.google.android.apps.maps");

                if (mapIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
                    startActivity(mapIntent);
                } else {
                    openGoogleMapsFallback(stall.getName() + " " + stall.getLocation());
                }
            } else {
                openGoogleMapsFallback(stall.getName() + " " + stall.getLocation());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening Google Maps: " + e.getMessage());
            Toast.makeText(getContext(), "Error opening Google Maps: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openGoogleMapsFallback(String query) {
        try {
            String encodedQuery = Uri.encode(query);
            Uri gmmIntentUri = Uri.parse("geo:0,0?q=" + encodedQuery);
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");

            if (mapIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + encodedQuery);
                Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
                startActivity(webIntent);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening Google Maps fallback: " + e.getMessage());
            Toast.makeText(getContext(), "Error opening Google Maps: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // BOTTOM SHEET - WITH IMAGE
    // ============================================================

    private void showBottomSheet(FoodStallItem stall) {
        selectedStall = stall;
        bottomSheet.setVisibility(View.VISIBLE);

        // Load stall image using Glide
        String imageUrl = stall.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_restaurant_placeholder)
                    .error(R.drawable.ic_restaurant_placeholder)
                    .centerCrop()
                    .into(ivStallImage);
            Log.d(TAG, "✅ Loading image for: " + stall.getName());
        } else {
            ivStallImage.setImageResource(R.drawable.ic_restaurant_placeholder);
            Log.d(TAG, "⚠️ No image URL for: " + stall.getName());
        }

        tvStallName.setText(stall.getName());
        tvStallLocation.setText(stall.getLocation() + " · " + stall.getDistance());

        double rating = stall.getRating();
        if (rating > 0) {
            tvStallRating.setText("★ " + String.format("%.1f", rating));
        } else {
            tvStallRating.setText("No reviews");
        }

        String crowd = stall.getCrowd();
        if ("low".equals(crowd)) {
            tvStallCrowd.setText("Low Crowd 😊");
            tvStallCrowd.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark));
            tvStallCrowd.setBackgroundResource(R.drawable.crowd_badge_low);
        } else if ("moderate".equals(crowd)) {
            tvStallCrowd.setText("Moderate 😐");
            tvStallCrowd.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark));
            tvStallCrowd.setBackgroundResource(R.drawable.crowd_badge_moderate);
        } else if ("high".equals(crowd)) {
            tvStallCrowd.setText("High Crowd 😰");
            tvStallCrowd.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark));
            tvStallCrowd.setBackgroundResource(R.drawable.crowd_badge_high);
        }
    }

    private void closeBottomSheet() {
        bottomSheet.setVisibility(View.GONE);
        selectedStall = null;
    }
}