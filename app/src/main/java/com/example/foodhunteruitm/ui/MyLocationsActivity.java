package com.example.foodhunteruitm.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.foodhunteruitm.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MyLocationsActivity extends AppCompatActivity {

    private ImageView ivBack;
    private RecyclerView rvLocations;
    private TextView tvNoLocations;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private List<LocationItem> locationList;
    private LocationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_locations);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        initViews();
        setupListeners();
        loadMyLocations();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        rvLocations = findViewById(R.id.rvLocations);
        tvNoLocations = findViewById(R.id.tvNoLocations);

        rvLocations.setLayoutManager(new LinearLayoutManager(this));
        locationList = new ArrayList<>();
        adapter = new LocationAdapter(locationList);
        rvLocations.setAdapter(adapter);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());
    }

    private void loadMyLocations() {
        String userId = auth.getCurrentUser().getUid();
        Log.d("MyLocations", "Loading locations for user: " + userId);

        firestore.collection("food_stalls")
                .whereEqualTo("addedBy", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d("MyLocations", "Found " + queryDocumentSnapshots.size() + " locations");

                    if (queryDocumentSnapshots.isEmpty()) {
                        tvNoLocations.setVisibility(View.VISIBLE);
                        rvLocations.setVisibility(View.GONE);
                        return;
                    }

                    tvNoLocations.setVisibility(View.GONE);
                    rvLocations.setVisibility(View.VISIBLE);
                    locationList.clear();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            LocationItem location = new LocationItem();
                            location.locationId = document.getString("locationId");
                            location.stallName = document.getString("stallName");
                            location.location = document.getString("location");
                            location.priceRange = document.getString("priceRange");
                            location.operatingHours = document.getString("operatingHours");
                            location.description = document.getString("description");

                            Object timestamp = document.get("timestamp");
                            if (timestamp instanceof com.google.firebase.Timestamp) {
                                location.timestamp = ((com.google.firebase.Timestamp) timestamp).toDate();
                            } else {
                                location.timestamp = new Date();
                            }

                            locationList.add(location);
                        } catch (Exception e) {
                            Log.e("MyLocations", "Error parsing location: " + e.getMessage());
                        }
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Log.e("MyLocations", "Failed to load locations: " + e.getMessage());
                    Toast.makeText(this, "Failed to load locations: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================================
    // INNER CLASS: LocationItem Model
    // ============================================================

    public static class LocationItem {
        public String locationId;
        public String stallName;
        public String location;
        public String priceRange;
        public String operatingHours;
        public String description;
        public Date timestamp;
    }

    // ============================================================
    // INNER CLASS: LocationAdapter
    // ============================================================

    private class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.ViewHolder> {
        private List<LocationItem> locations;

        public LocationAdapter(List<LocationItem> locations) {
            this.locations = locations;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_location, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            LocationItem location = locations.get(position);

            holder.tvStallName.setText(location.stallName != null ? location.stallName : "Unknown Stall");
            holder.tvLocation.setText(location.location != null ? "📍 " + location.location : "📍 Unknown location");

            // Price range
            if (location.priceRange != null && !location.priceRange.isEmpty()) {
                holder.tvPriceRange.setVisibility(View.VISIBLE);
                holder.tvPriceRange.setText("💰 " + location.priceRange);
            } else {
                holder.tvPriceRange.setVisibility(View.GONE);
            }

            // Hours
            if (location.operatingHours != null && !location.operatingHours.isEmpty()) {
                holder.tvHours.setVisibility(View.VISIBLE);
                holder.tvHours.setText("🕐 " + location.operatingHours);
            } else {
                holder.tvHours.setVisibility(View.GONE);
            }

            // Description
            if (location.description != null && !location.description.isEmpty()) {
                holder.tvDescription.setVisibility(View.VISIBLE);
                holder.tvDescription.setText("📝 " + location.description);
            } else {
                holder.tvDescription.setVisibility(View.GONE);
            }

            // Time
            if (location.timestamp != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault());
                holder.tvTime.setText("Added: " + sdf.format(location.timestamp));
            } else {
                holder.tvTime.setText("Added: Just now");
            }
        }

        @Override
        public int getItemCount() {
            return locations.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvStallName, tvLocation, tvPriceRange, tvHours, tvDescription, tvTime;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvStallName = itemView.findViewById(R.id.tvStallName);
                tvLocation = itemView.findViewById(R.id.tvLocation);
                tvPriceRange = itemView.findViewById(R.id.tvPriceRange);
                tvHours = itemView.findViewById(R.id.tvHours);
                tvDescription = itemView.findViewById(R.id.tvDescription);
                tvTime = itemView.findViewById(R.id.tvTime);
            }
        }
    }
}