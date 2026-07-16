package com.example.foodhunteruitm.ui;

import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.utils.DataManager;
import com.example.foodhunteruitm.utils.LocationManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {

    // ===== INTERFACE =====
    public interface HomeFragmentListener {
        void onNotificationClick();
        void onSearchClick();
        void onStallClick(FoodStallItem stall);
    }

    // ===== VIEWS =====
    private TextView tvGreeting, tvUserName;
    private TextView tvLowCrowdCount, tvModerateCrowdCount, tvHighCrowdCount;
    private TextView tvStallCount;
    private LinearLayout llStallContainer;
    private FrameLayout flNotificationBell;
    private View viewUnreadDot;
    private LinearLayout llSearchBar;
    private LinearLayout llRefresh;
    private ImageView ivRefresh;
    private TextView filterAll, filterLowCrowd, filterNearest, filterTopRated, filterAffordable;
    private TextView selectedFilter;

    // ===== DATA =====
    private List<FoodStallItem> allStalls;
    private List<FoodStallItem> filteredStalls;
    private boolean isRefreshing = false;

    // ===== SERVICES =====
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private LocationManager locationManager;
    private DataManager dataManager;

    // ===== LISTENER =====
    private HomeFragmentListener listener;

    // ===== CONSTANTS =====
    private double currentLat = 3.0712;
    private double currentLng = 101.5378;

    // ============================================================
    // LIFECYCLE
    // ============================================================

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof HomeFragmentListener) {
            listener = (HomeFragmentListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement HomeFragmentListener");
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        listener = null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        locationManager = LocationManager.getInstance(requireContext());
        dataManager = DataManager.getInstance(requireContext());

        initViews(view);
        setupListeners();
        loadUserData();

        getCurrentLocationAndLoadPlaces();

        selectedFilter = filterAll;
        updateFilterChipStyles();

        return view;
    }

    // ============================================================
    // INITIALIZATION
    // ============================================================

    private void initViews(View view) {
        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvUserName = view.findViewById(R.id.tvUserName);
        tvLowCrowdCount = view.findViewById(R.id.tvLowCrowdCount);
        tvModerateCrowdCount = view.findViewById(R.id.tvModerateCrowdCount);
        tvHighCrowdCount = view.findViewById(R.id.tvHighCrowdCount);
        tvStallCount = view.findViewById(R.id.tvStallCount);
        llStallContainer = view.findViewById(R.id.llStallContainer);
        flNotificationBell = view.findViewById(R.id.flNotificationBell);
        viewUnreadDot = view.findViewById(R.id.viewUnreadDot);
        llSearchBar = view.findViewById(R.id.llSearchBar);
        llRefresh = view.findViewById(R.id.llRefresh);
        ivRefresh = view.findViewById(R.id.ivRefresh);
        filterAll = view.findViewById(R.id.filterAll);
        filterLowCrowd = view.findViewById(R.id.filterLowCrowd);
        filterNearest = view.findViewById(R.id.filterNearest);
        filterTopRated = view.findViewById(R.id.filterTopRated);
        filterAffordable = view.findViewById(R.id.filterAffordable);

        setGreetingWithTimeOnly();
    }

    private void setupListeners() {
        flNotificationBell.setOnClickListener(v -> {
            if (listener != null) listener.onNotificationClick();
        });

        llSearchBar.setOnClickListener(v -> {
            if (getActivity() != null) {
                startActivity(new Intent(getActivity(), SearchActivity.class));
            }
        });

        // ✅ Refresh Button Click
        llRefresh.setOnClickListener(v -> refreshData());

        filterAll.setOnClickListener(v -> selectFilter(filterAll));
        filterLowCrowd.setOnClickListener(v -> selectFilter(filterLowCrowd));
        filterNearest.setOnClickListener(v -> selectFilter(filterNearest));
        filterTopRated.setOnClickListener(v -> selectFilter(filterTopRated));
        filterAffordable.setOnClickListener(v -> selectFilter(filterAffordable));
    }

    // ============================================================
    // REFRESH DATA
    // ============================================================

    private void refreshData() {
        if (isRefreshing) return;

        isRefreshing = true;
        startRefreshAnimation();

        // ✅ Safe Toast
        if (getContext() != null) {
            Toast.makeText(getContext(), "Refreshing...", Toast.LENGTH_SHORT).show();
        }

        // Get latest location
        locationManager.getCurrentLocation(new LocationManager.LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                if (!isAdded() || getActivity() == null) {
                    stopRefreshAnimation();
                    isRefreshing = false;
                    return;
                }

                currentLat = location.getLatitude();
                currentLng = location.getLongitude();
                dataManager.updateLocation(currentLat, currentLng);

                dataManager.refreshData(currentLat, currentLng, new DataManager.DataLoadListener() {
                    @Override
                    public void onDataLoaded(List<FoodStallItem> stalls) {
                        if (!isAdded() || getActivity() == null) return;
                        allStalls = stalls;
                        updateUI();
                        stopRefreshAnimation();
                        isRefreshing = false;
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "✅ Updated! Found " + stalls.size() + " places", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onError(String error) {
                        if (!isAdded() || getActivity() == null) return;
                        Log.e("HomeFragment", "Refresh error: " + error);
                        stopRefreshAnimation();
                        isRefreshing = false;
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Error refreshing: " + error, Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded() || getActivity() == null) {
                    stopRefreshAnimation();
                    isRefreshing = false;
                    return;
                }
                Log.e("HomeFragment", "Location error: " + error);
                // Use cached location
                dataManager.refreshData(currentLat, currentLng, new DataManager.DataLoadListener() {
                    @Override
                    public void onDataLoaded(List<FoodStallItem> stalls) {
                        if (!isAdded() || getActivity() == null) return;
                        allStalls = stalls;
                        updateUI();
                        stopRefreshAnimation();
                        isRefreshing = false;
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "✅ Updated! Found " + stalls.size() + " places", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onError(String error) {
                        if (!isAdded() || getActivity() == null) return;
                        Log.e("HomeFragment", "Refresh error: " + error);
                        stopRefreshAnimation();
                        isRefreshing = false;
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Error refreshing: " + error, Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });
    }

    // ============================================================
    // REFRESH ANIMATION
    // ============================================================

    private void startRefreshAnimation() {
        if (ivRefresh != null) {
            RotateAnimation rotate = new RotateAnimation(
                    0, 360,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f
            );
            rotate.setDuration(800);
            rotate.setRepeatCount(Animation.INFINITE);
            rotate.setInterpolator(new LinearInterpolator());
            ivRefresh.startAnimation(rotate);
        }
    }

    private void stopRefreshAnimation() {
        if (ivRefresh != null) {
            ivRefresh.clearAnimation();
        }
    }

    // ============================================================
    // LOCATION & DATA LOADING
    // ============================================================

    private void getCurrentLocationAndLoadPlaces() {
        locationManager.getCurrentLocation(new LocationManager.LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                if (!isAdded() || getActivity() == null) return;
                currentLat = location.getLatitude();
                currentLng = location.getLongitude();
                dataManager.updateLocation(currentLat, currentLng);
                Log.d("HomeFragment", "Location: " + currentLat + ", " + currentLng);
                loadFoodPlaces();
            }

            @Override
            public void onError(String error) {
                if (!isAdded() || getActivity() == null) return;
                Log.e("HomeFragment", "Location error: " + error);
                currentLat = 3.0712;
                currentLng = 101.5378;
                dataManager.updateLocation(currentLat, currentLng);
                loadFoodPlaces();
            }
        });
    }

    private void loadFoodPlaces() {
        // ✅ Check if context is available before showing Toast
        if (getContext() == null || !isAdded()) return;

        Toast.makeText(getContext(), "Loading food places...", Toast.LENGTH_SHORT).show();

        dataManager.loadData(currentLat, currentLng, new DataManager.DataLoadListener() {
            @Override
            public void onDataLoaded(List<FoodStallItem> places) {
                // ✅ Check context before UI updates
                if (!isAdded() || getActivity() == null || getContext() == null) return;

                allStalls = places;
                updateUI();
                Toast.makeText(getContext(), "Found " + places.size() + " food places", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String error) {
                if (!isAdded() || getActivity() == null || getContext() == null) return;

                Log.e("HomeFragment", "Error loading data: " + error);
                Toast.makeText(getContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                loadSampleData();
            }
        });
    }

    private void loadSampleData() {
        allStalls = new ArrayList<>();
        allStalls.add(new FoodStallItem("1", "Warung Kak Ina", "Canteen Utama", "0.2 km",
                "RM 3 from", 4.7, 234, "low", "", "7:00am – 3:00pm"));
        allStalls.add(new FoodStallItem("2", "Station Mee Goreng", "Food Court Lvl 2", "0.3 km",
                "RM 4 from", 4.6, 156, "low", "", "10:00am – 9:00pm"));
        allStalls.add(new FoodStallItem("3", "Café Kolej Melati", "Kolej Melati", "0.4 km",
                "RM 5 from", 4.3, 89, "moderate", "", "8:00am – 5:00pm"));
        allStalls.add(new FoodStallItem("4", "Kedai Mak Teh", "Canteen B", "0.6 km",
                "RM 3 from", 4.5, 112, "high", "", "6:00am – 2:00pm"));
        allStalls.add(new FoodStallItem("5", "Gerai Pak Long", "Pintu Masuk Utama", "0.8 km",
                "RM 2 from", 4.2, 67, "low", "", "24 hours"));

        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> updateUI());
        } else {
            updateUI();
        }
    }

    // ============================================================
    // USER DATA
    // ============================================================

    private void loadUserData() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            String displayName = user.getDisplayName();
            if (displayName != null && !displayName.isEmpty()) {
                tvUserName.setText(displayName);
                setGreetingWithName(displayName);
            } else {
                firestore.collection("users")
                        .document(user.getUid())
                        .get()
                        .addOnSuccessListener(doc -> {
                            String name = doc.getString("displayName");
                            if (name != null && !name.isEmpty()) {
                                tvUserName.setText(name);
                                setGreetingWithName(name);
                            } else {
                                setFallbackName(user.getEmail());
                            }
                        })
                        .addOnFailureListener(e -> setFallbackName(user.getEmail()));
            }
        } else {
            tvUserName.setText("Guest");
            setGreetingWithName("Guest");
        }
    }

    private void setFallbackName(String email) {
        String name = "User";
        if (email != null && !email.isEmpty()) {
            String[] parts = email.split("@");
            if (parts.length > 0) {
                name = parts[0];
                if (name.length() > 1) {
                    name = name.substring(0, 1).toUpperCase() + name.substring(1);
                }
            }
        }
        tvUserName.setText(name);
        setGreetingWithName(name);
    }

    private void setGreetingWithName(String userName) {
        tvGreeting.setText(getTimeBasedGreeting());
        tvUserName.setText(userName);
    }

    private void setGreetingWithTimeOnly() {
        tvGreeting.setText(getTimeBasedGreeting());
    }

    private String getTimeBasedGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) return "Good morning 👋";
        if (hour >= 12 && hour < 17) return "Good afternoon 👋";
        if (hour >= 17 && hour < 21) return "Good evening 👋";
        return "Good night 🌙";
    }

    // ============================================================
    // FILTER METHODS
    // ============================================================

    private void selectFilter(TextView filter) {
        selectedFilter = filter;
        updateFilterChipStyles();
        updateUI();
    }

    private void updateFilterChipStyles() {
        if (filterAll == null) return;

        TextView[] filters = {filterAll, filterLowCrowd, filterNearest, filterTopRated, filterAffordable};
        for (TextView f : filters) {
            if (f == selectedFilter) {
                f.setBackgroundResource(R.drawable.filter_chip_selected);
                f.setTextColor(getResources().getColor(android.R.color.white));
            } else {
                f.setBackgroundResource(R.drawable.filter_chip_normal);
                f.setTextColor(getResources().getColor(R.color.text_secondary));
            }
        }
    }

    // ============================================================
    // UI UPDATE
    // ============================================================

    private void updateUI() {
        if (getActivity() == null) return;

        getActivity().runOnUiThread(() -> {
            try {
                if (allStalls == null || allStalls.isEmpty()) {
                    tvStallCount.setText("No stalls found");
                    llStallContainer.removeAllViews();
                    return;
                }
                updateCrowdSummary();
                filterAndDisplayStalls();
            } catch (Exception e) {
                Log.e("HomeFragment", "Error updating UI: " + e.getMessage());
            }
        });
    }

    private void updateCrowdSummary() {
        if (tvLowCrowdCount == null || tvModerateCrowdCount == null || tvHighCrowdCount == null) return;

        int low = 0, moderate = 0, high = 0;
        for (FoodStallItem s : allStalls) {
            if ("low".equals(s.getCrowd())) low++;
            else if ("moderate".equals(s.getCrowd())) moderate++;
            else if ("high".equals(s.getCrowd())) high++;
        }
        tvLowCrowdCount.setText(String.valueOf(low));
        tvModerateCrowdCount.setText(String.valueOf(moderate));
        tvHighCrowdCount.setText(String.valueOf(high));
    }

    private void filterAndDisplayStalls() {
        if (tvStallCount == null || llStallContainer == null) return;

        filteredStalls = new ArrayList<>(allStalls);
        String tag = (String) selectedFilter.getText();

        if ("Low Crowd".equals(tag)) {
            filteredStalls.removeIf(s -> !"low".equals(s.getCrowd()));
        } else if ("Affordable".equals(tag)) {
            filteredStalls.removeIf(s -> !s.getPrice().startsWith("RM 1") &&
                    !s.getPrice().startsWith("RM 2") &&
                    !s.getPrice().startsWith("RM 3"));
        } else if ("Nearest".equals(tag)) {
            filteredStalls.sort((a, b) -> Double.compare(a.getDistanceInMeters(), b.getDistanceInMeters()));
        } else if ("Top Rated".equals(tag)) {
            filteredStalls.sort((a, b) -> Double.compare(b.getRating(), a.getRating()));
        }

        tvStallCount.setText(filteredStalls.size() + " stalls nearby");
        displayStalls();
    }

    private void displayStalls() {
        if (llStallContainer == null) return;

        llStallContainer.removeAllViews();

        for (FoodStallItem stall : filteredStalls) {
            try {
                View stallView = createStallView(stall);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, 0, 12);
                stallView.setLayoutParams(params);
                llStallContainer.addView(stallView);
            } catch (Exception e) {
                Log.e("HomeFragment", "Error creating stall view: " + e.getMessage());
            }
        }

        if (filteredStalls.isEmpty()) {
            TextView empty = new TextView(getContext());
            empty.setText("No stalls found");
            empty.setTextColor(getResources().getColor(R.color.text_secondary));
            empty.setPadding(0, 20, 0, 20);
            llStallContainer.addView(empty);
        }
    }

    // ============================================================
    // CREATE STALL VIEW
    // ============================================================

    private View createStallView(FoodStallItem stall) {
        View view = getLayoutInflater().inflate(R.layout.item_food_stall, null);

        TextView tvName = view.findViewById(R.id.tvStallName);
        TextView tvLocation = view.findViewById(R.id.tvLocation);
        TextView tvRating = view.findViewById(R.id.tvRating);
        TextView tvCrowdBadge = view.findViewById(R.id.tvCrowdBadge);
        TextView tvPrice = view.findViewById(R.id.tvPrice);
        TextView tvOpenStatus = view.findViewById(R.id.tvOpenStatus);

        tvName.setText(stall.getName());
        tvLocation.setText(stall.getLocation() + " · " + stall.getDistance());

        double rating = stall.getRating();
        int reviewCount = stall.getReviewCount();
        if (rating > 0 && reviewCount > 0) {
            tvRating.setText("★ " + String.format("%.1f", rating));
        } else if (reviewCount > 0 && rating == 0) {
            tvRating.setText("★ N/A");
        } else {
            tvRating.setText("No reviews");
        }

        tvPrice.setText(stall.getPrice());

        boolean isOpen = stall.isOpen();
        if (isOpen) {
            tvOpenStatus.setText("Open now");
            tvOpenStatus.setBackgroundResource(R.drawable.open_status_bg);
            tvOpenStatus.setTextColor(ContextCompat.getColor(getContext(), android.R.color.holo_green_dark));
        } else {
            tvOpenStatus.setText("Closed");
            tvOpenStatus.setBackgroundResource(R.drawable.closed_status_bg);
            tvOpenStatus.setTextColor(ContextCompat.getColor(getContext(), android.R.color.holo_red_dark));
        }

        String crowd = stall.getCrowd();
        if ("low".equals(crowd)) {
            tvCrowdBadge.setText("● Low Crowd");
            tvCrowdBadge.setTextColor(ContextCompat.getColor(getContext(), android.R.color.holo_green_dark));
            tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_low);
        } else if ("moderate".equals(crowd)) {
            tvCrowdBadge.setText("● Moderate");
            tvCrowdBadge.setTextColor(ContextCompat.getColor(getContext(), android.R.color.holo_orange_dark));
            tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_moderate);
        } else if ("high".equals(crowd)) {
            tvCrowdBadge.setText("● High Crowd");
            tvCrowdBadge.setTextColor(ContextCompat.getColor(getContext(), android.R.color.holo_red_dark));
            tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_high);
        }

        view.setOnClickListener(v -> {
            if (listener != null) {
                listener.onStallClick(stall);
            } else {
                Intent intent = new Intent(getContext(), StallDetailActivity.class);
                intent.putExtra("stall", stall);
                startActivity(intent);
            }
        });

        return view;
    }

    public void updateNotificationDot(boolean hasUnread) {
        if (viewUnreadDot != null) {
            viewUnreadDot.setVisibility(hasUnread ? View.VISIBLE : View.GONE);
        }
    }
}