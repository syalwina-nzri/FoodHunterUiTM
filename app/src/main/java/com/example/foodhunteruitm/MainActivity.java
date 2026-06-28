package com.example.foodhunteruitm;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        // First Time Launch: Default into your Placeholder Home screen module
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new PlaceholderFragment("Welcome to Home Screen!"))
                    .commit();
        }

        bottomNav.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment selectedFragment = null;
                int id = item.getItemId();

                if (id == R.id.nav_home) {
                    selectedFragment = new PlaceholderFragment("Home Screen Module");

                } else if (id == R.id.nav_map) {
                    selectedFragment = new PlaceholderFragment("Google Maps Screen");

                } else if (id == R.id.nav_add_stall) {
                    // 🟢 REDIRECTS TO ADD STALL SCREEN LAYOUT WRAPPER PLACEHOLDER
                    selectedFragment = new PlaceholderFragment("Add New Campus Stall Layout");

                } else if (id == R.id.nav_notification) {
                    selectedFragment = new NotificationListFragment();

                } else if (id == R.id.nav_profile) {
                    selectedFragment = new PlaceholderFragment("User Profile Screen");
                }

                if (selectedFragment != null) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, selectedFragment)
                            .commit();
                }
                return true;
            }
        });
    }
}