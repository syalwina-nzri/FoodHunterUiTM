package com.example.foodhunteruitm.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.utils.DataManager;
import com.example.foodhunteruitm.utils.LocationManager;

import java.util.ArrayList;
import java.util.List;

public class SearchActivity extends AppCompatActivity {

    // ===== VIEWS =====
    private ImageButton btnBack, btnClear;
    private EditText etSearch;
    private TextView tvResultCount;
    private RecyclerView rvResults;
    private LinearLayout llEmptyState;

    // Sort filters
    private TextView sortNearest, sortTopRated, sortPriceLow;
    private TextView crowdAny, crowdLow, crowdModerate, crowdHigh;

    // ===== DATA =====
    private List<FoodStallItem> allStalls;
    private List<FoodStallItem> filteredStalls;
    private FoodStallAdapter adapter;

    // ===== SERVICES =====
    private LocationManager locationManager;
    private DataManager dataManager;

    // ===== STATE =====
    private String currentSort = "Nearest";
    private String currentCrowd = "all";
    private double currentLat = 3.0712;
    private double currentLng = 101.5378;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        locationManager = LocationManager.getInstance(this);
        dataManager = DataManager.getInstance(this);

        initViews();
        getLocationAndLoadData();
        setupListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        btnClear = findViewById(R.id.btnClear);
        etSearch = findViewById(R.id.etSearch);
        tvResultCount = findViewById(R.id.tvResultCount);
        rvResults = findViewById(R.id.rvSearchResults);
        llEmptyState = findViewById(R.id.llEmptyState);

        sortNearest = findViewById(R.id.sortNearest);
        sortTopRated = findViewById(R.id.sortTopRated);
        sortPriceLow = findViewById(R.id.sortPriceLow);

        crowdAny = findViewById(R.id.crowdAny);
        crowdLow = findViewById(R.id.crowdLow);
        crowdModerate = findViewById(R.id.crowdModerate);
        crowdHigh = findViewById(R.id.crowdHigh);

        rvResults.setLayoutManager(new LinearLayoutManager(this));
        filteredStalls = new ArrayList<>();

        adapter = new FoodStallAdapter(filteredStalls, new FoodStallAdapter.OnStallClickListener() {
            @Override
            public void onStallClick(FoodStallItem stall) {
                Intent intent = new Intent(SearchActivity.this, StallDetailActivity.class);
                intent.putExtra("stall", stall);
                startActivity(intent);
            }
        });
        rvResults.setAdapter(adapter);
    }

    // ============================================================
    // LOCATION & DATA LOADING
    // ============================================================

    private void getLocationAndLoadData() {
        locationManager.getCurrentLocation(new LocationManager.LocationCallback() {
            @Override
            public void onLocationReceived(android.location.Location location) {
                currentLat = location.getLatitude();
                currentLng = location.getLongitude();
                dataManager.updateLocation(currentLat, currentLng);
                loadDataFromManager();
            }

            @Override
            public void onError(String error) {
                Log.e("SearchActivity", "Location error: " + error);
                currentLat = 3.0712;
                currentLng = 101.5378;
                dataManager.updateLocation(currentLat, currentLng);
                loadDataFromManager();
            }
        });
    }

    private void loadDataFromManager() {
        if (dataManager.isDataLoaded()) {
            Log.d("SearchActivity", "✅ Using CACHED data from DataManager");
            allStalls = dataManager.getStalls();
            performSearch();
            Toast.makeText(this, "Found " + allStalls.size() + " places", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Loading food places...", Toast.LENGTH_SHORT).show();
            dataManager.loadData(currentLat, currentLng, new DataManager.DataLoadListener() {
                @Override
                public void onDataLoaded(List<FoodStallItem> stalls) {
                    allStalls = stalls;
                    performSearch();
                    Toast.makeText(SearchActivity.this, "Found " + allStalls.size() + " places", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String error) {
                    Log.e("SearchActivity", "Error loading data: " + error);
                    allStalls = new ArrayList<>();
                    performSearch();
                    Toast.makeText(SearchActivity.this, "Error loading data", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                performSearch();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnClear.setOnClickListener(v -> etSearch.setText(""));

        sortNearest.setOnClickListener(v -> selectSort(sortNearest, "Nearest"));
        sortTopRated.setOnClickListener(v -> selectSort(sortTopRated, "Top Rated"));
        sortPriceLow.setOnClickListener(v -> selectSort(sortPriceLow, "Price: Low"));

        crowdAny.setOnClickListener(v -> selectCrowd(crowdAny, "all"));
        crowdLow.setOnClickListener(v -> selectCrowd(crowdLow, "low"));
        crowdModerate.setOnClickListener(v -> selectCrowd(crowdModerate, "moderate"));
        crowdHigh.setOnClickListener(v -> selectCrowd(crowdHigh, "high"));
    }

    private void selectSort(TextView selected, String sort) {
        resetSorts();
        selected.setBackgroundResource(R.drawable.filter_chip_selected);
        selected.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        currentSort = sort;
        performSearch();
    }

    private void resetSorts() {
        TextView[] sorts = {sortNearest, sortTopRated, sortPriceLow};
        for (TextView s : sorts) {
            s.setBackgroundResource(R.drawable.filter_chip_normal);
            s.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    private void selectCrowd(TextView selected, String crowd) {
        resetCrowds();
        selected.setBackgroundResource(R.drawable.filter_chip_selected);
        selected.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        currentCrowd = crowd;
        performSearch();
    }

    private void resetCrowds() {
        TextView[] crowds = {crowdAny, crowdLow, crowdModerate, crowdHigh};
        for (TextView c : crowds) {
            c.setBackgroundResource(R.drawable.filter_chip_normal);
            c.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    private void performSearch() {
        if (allStalls == null || allStalls.isEmpty()) {
            filteredStalls.clear();
            adapter.updateStalls(filteredStalls);
            updateResultCount();
            return;
        }

        String query = etSearch.getText().toString().trim().toLowerCase();
        filteredStalls.clear();

        for (FoodStallItem stall : allStalls) {
            boolean matchesSearch = query.isEmpty() ||
                    stall.getName().toLowerCase().contains(query) ||
                    stall.getLocation().toLowerCase().contains(query);

            boolean matchesCrowd = "all".equals(currentCrowd) ||
                    stall.getCrowd().equals(currentCrowd);

            if (matchesSearch && matchesCrowd) {
                filteredStalls.add(stall);
            }
        }

        applySorting();
        adapter.updateStalls(filteredStalls);
        updateResultCount();
    }

    private void applySorting() {
        if ("Nearest".equals(currentSort)) {
            filteredStalls.sort((a, b) -> Double.compare(a.getDistanceInMeters(), b.getDistanceInMeters()));
        } else if ("Top Rated".equals(currentSort)) {
            filteredStalls.sort((a, b) -> Double.compare(b.getRating(), a.getRating()));
        } else if ("Price: Low".equals(currentSort)) {
            filteredStalls.sort((a, b) -> a.getPrice().compareTo(b.getPrice()));
        }
    }

    private void updateResultCount() {
        int count = filteredStalls.size();
        String query = etSearch.getText().toString().trim();

        if (count == 0) {
            tvResultCount.setText("0 results" + (query.isEmpty() ? "" : " for \"" + query + "\""));
            rvResults.setVisibility(View.GONE);
            llEmptyState.setVisibility(View.VISIBLE);
        } else {
            tvResultCount.setText(count + " result" + (count > 1 ? "s" : "") +
                    (query.isEmpty() ? "" : " for \"" + query + "\""));
            rvResults.setVisibility(View.VISIBLE);
            llEmptyState.setVisibility(View.GONE);
        }
    }
}