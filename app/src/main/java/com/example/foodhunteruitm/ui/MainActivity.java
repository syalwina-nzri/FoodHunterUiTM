package com.example.foodhunteruitm.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

import java.io.Serializable;

public class MainActivity extends AppCompatActivity
        implements HomeFragment.HomeFragmentListener {

    // ===== VIEWS =====
    private BottomNavigationView bottomNavigationView;

    // ===== FRAGMENTS =====
    private HomeFragment homeFragment;
    private MapFragment mapFragment;
    private AddFragment addFragment;
    private AlertsFragment alertsFragment;
    private ProfileFragment profileFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigationView = findViewById(R.id.bottom_navigation);

        homeFragment = new HomeFragment();
        mapFragment = new MapFragment();
        addFragment = new AddFragment();
        alertsFragment = new AlertsFragment();
        profileFragment = new ProfileFragment();

        loadFragment(homeFragment);

        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();

                if (id == R.id.navigation_home) {
                    loadFragment(homeFragment);
                    return true;
                } else if (id == R.id.navigation_map) {
                    loadFragment(mapFragment);
                    return true;
                } else if (id == R.id.navigation_add) {
                    loadFragment(addFragment);
                    return true;
                } else if (id == R.id.navigation_alerts) {
                    loadFragment(alertsFragment);
                    return true;
                } else if (id == R.id.navigation_profile) {
                    loadFragment(profileFragment);
                    return true;
                }
                return false;
            }
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    // ============================================================
    // IMPLEMENT HomeFragmentListener INTERFACE
    // ============================================================

    @Override
    public void onNotificationClick() {
        loadFragment(alertsFragment);
        bottomNavigationView.setSelectedItemId(R.id.navigation_alerts);
    }

    @Override
    public void onSearchClick() {
        startActivity(new Intent(this, SearchActivity.class));
    }

    @Override
    public void onStallClick(FoodStallItem stall) {
        if (stall != null) {
            Intent intent = new Intent(this, StallDetailActivity.class);
            intent.putExtra("stall", (Serializable) stall);
            startActivity(intent);
        } else {
            // Toast is handled in HomeFragment
        }
    }

    @Override
    public void onBackPressed() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (current != null && !(current instanceof HomeFragment)) {
            loadFragment(homeFragment);
            bottomNavigationView.setSelectedItemId(R.id.navigation_home);
        } else {
            super.onBackPressed();
        }
    }
}