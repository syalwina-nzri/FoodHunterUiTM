package com.example.foodhunteruitm;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;

public class NotificationListFragment extends Fragment {

    private FirebaseFirestore firestoreDb;
    private ArrayList<String> liveAlertsList;
    private ArrayAdapter<String> listAdapter;

    // Mock user GPS location coordinates (e.g., UiTM Shah Alam / Lendu)
    private final double userLatitude = 3.0697;
    private final double userLongitude = 101.5036;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {

        // 1. Programmatic Layout Construction
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 48, 48, 48);
        layout.setBackgroundColor(android.graphics.Color.parseColor("#F4F6F4")); // Updated to Page Background spec

        TextView title = new TextView(getContext());
        title.setText("Your Live Alerts Hub 📡");
        title.setTextSize(24);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(android.graphics.Color.parseColor("#1A1A1A")); // Text Primary spec
        title.setPadding(0, 0, 0, 12);
        layout.addView(title);

        TextView subtitle = new TextView(getContext());
        subtitle.setText("Real-time updates tied directly to your reports:");
        subtitle.setTextSize(14);
        subtitle.setTextColor(android.graphics.Color.parseColor("#6B7280")); // Text Secondary spec
        subtitle.setPadding(0, 0, 0, 32);
        layout.addView(subtitle);

        ListView listView = new ListView(getContext());
        layout.addView(listView);

        // 2. Initialize Data Objects
        liveAlertsList = new ArrayList<>();
        firestoreDb = FirebaseFirestore.getInstance();

        if (getContext() != null) {
            // Styled custom adapter renderer to handle dynamic badge backgrounds matching specifications
            listAdapter = new ArrayAdapter<String>(getContext(), android.R.layout.simple_list_item_1, liveAlertsList) {
                @NonNull
                @Override
                public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                    TextView textView = (TextView) super.getView(position, convertView, parent);
                    String itemText = getItem(position);

                    textView.setTextSize(14);
                    textView.setPadding(32, 32, 32, 32);
                    textView.setTextColor(android.graphics.Color.parseColor("#1A1A1A"));

                    if (itemText != null) {
                        if (itemText.contains("PACKED") || itemText.contains("heavily crowded")) {
                            textView.setBackgroundColor(android.graphics.Color.parseColor("#FEF2F2")); // High Crowd Bg
                            textView.setTextColor(android.graphics.Color.parseColor("#DC2626"));     // High Crowd Text
                        } else if (itemText.contains("moderate crowd") || itemText.contains("running moderate")) {
                            textView.setBackgroundColor(android.graphics.Color.parseColor("#FFFBEB")); // Mod Crowd Bg
                            textView.setTextColor(android.graphics.Color.parseColor("#B45309"));     // Mod Crowd Text
                        } else if (itemText.contains("empty") || itemText.contains("running low")) {
                            textView.setBackgroundColor(android.graphics.Color.parseColor("#F0FDF4")); // Low Crowd Bg
                            textView.setTextColor(android.graphics.Color.parseColor("#15803D"));     // Low Crowd Text
                        }
                    }
                    return textView;
                }
            };
            listView.setAdapter(listAdapter);
        }

        // 3. START SYNCED USER ALERTS LISTENER
        listenForUserSpecificAlerts();

        return layout;
    }

    private void listenForUserSpecificAlerts() {
        // 🔒 AUTH CHECK: Grab the unique current user ID session context safely
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            liveAlertsList.clear();
            liveAlertsList.add("⚠️ Please login to view your personalized notification updates.");
            if (listAdapter != null) listAdapter.notifyDataSetChanged();
            return;
        }

        String loggedInUserId = currentUser.getUid();

        // 🟢 SYNCED FILTER LOGIC: Pull alerts filtered strictly for the active user account
        firestoreDb.collection("notifications")
                .whereEqualTo("userId", loggedInUserId) // 👈 Links data directly to current logged in account
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot value, @Nullable FirebaseFirestoreException error) {
                        if (error != null) {
                            if (getContext() != null) {
                                Toast.makeText(getContext(), "Sync Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                            return;
                        }

                        if (value != null) {
                            liveAlertsList.clear();

                            for (QueryDocumentSnapshot doc : value) {
                                String alertMessage = doc.getString("alertMessage");
                                Double stallLat = doc.getDouble("latitude");
                                Double stallLng = doc.getDouble("longitude");

                                if (alertMessage != null) {
                                    // GPS Proximity Filter validation layer
                                    if (stallLat != null && stallLng != null) {
                                        double distance = calculateDistanceInMeters(userLatitude, userLongitude, stallLat, stallLng);
                                        if (distance > 500) {
                                            continue; // Skips alerts that are far away from user location coordinates
                                        }
                                    }
                                    liveAlertsList.add(alertMessage);
                                }
                            }
                            listAdapter.notifyDataSetChanged();
                        }
                    }
                });
    }

    private double calculateDistanceInMeters(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371e3; // Earth's radius in meters
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double deltaPhi = Math.toRadians(lat2 - lat1);
        double deltaLambda = Math.toRadians(lon2 - lon1);

        double a = Math.sin(deltaPhi / 2) * Math.sin(deltaPhi / 2) +
                Math.cos(phi1) * Math.cos(phi2) *
                        Math.sin(deltaLambda / 2) * Math.sin(deltaLambda / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return R * c;
    }
}