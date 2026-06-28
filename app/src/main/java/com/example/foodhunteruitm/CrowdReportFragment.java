package com.example.foodhunteruitm;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.Map;

public class CrowdReportFragment extends Fragment {

    private FirebaseFirestore firestoreDb;
    private Notification notificationHelper;
    private String currentStallId = "unknown_stall";
    private String currentStallName = "Food Stall";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_crowd_report, container, false);

        firestoreDb = FirebaseFirestore.getInstance();
        if (getContext() != null) {
            notificationHelper = new Notification(getContext());
        }

        // DYNAMIC RECEIVER: Read the passed stall data from Member 2's screen page safely
        if (getArguments() != null) {
            currentStallId = getArguments().getString("SELECTED_STALL_ID", "unknown_stall");
            currentStallName = getArguments().getString("SELECTED_STALL_NAME", "Food Stall");
        }

        // Dynamically update your UI title header text to show the actual stall name!
        TextView tvSubheading = view.findViewById(R.id.tvSubheading);
        if (tvSubheading != null) {
            tvSubheading.setText("Reporting live queue for: " + currentStallName);
        }

        RadioGroup rgCrowdLevels = view.findViewById(R.id.rgCrowdLevels);
        Button btnSubmitReport = view.findViewById(R.id.btnSubmitReport);

        btnSubmitReport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 1. CHECK IF USER IS LOGGED IN
                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                if (currentUser == null) {
                    Toast.makeText(getContext(), "Error: You must be logged in to report crowd levels!", Toast.LENGTH_LONG).show();
                    return; // Stops submission completely if session doesn't exist
                }

                // Grab their real unique database ID string automatically
                String loggedInUserId = currentUser.getUid();

                int selectedId = rgCrowdLevels.getCheckedRadioButtonId();
                if (selectedId == -1) {
                    Toast.makeText(getContext(), "Please choose a crowd status level.", Toast.LENGTH_SHORT).show();
                    return;
                }

                final String userVote;
                if (selectedId == R.id.rbModerate) {
                    userVote = "Moderate";
                } else if (selectedId == R.id.rbHigh) {
                    userVote = "High";
                } else {
                    userVote = "Low";
                }

                // 2. MAP PAYLOAD MATCHING YOUR EXACT TEAM SPECIFICATIONS
                Map<String, Object> reportPayload = new HashMap<>();
                reportPayload.put("foodId", currentStallId);       // Match common field name
                reportPayload.put("userId", loggedInUserId);       // Connected directly to their account!
                reportPayload.put("crowdLevel", userVote);         // Match common field name
                reportPayload.put("timestamp", Timestamp.now());

                // 3. SAVE TO LOWERCASE UNDERSCORE COLLECTION
                firestoreDb.collection("crowd_reports") // Match team collection name
                        .add(reportPayload)
                        .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                            @Override
                            public void onSuccess(DocumentReference documentReference) {
                                Toast.makeText(getContext(), "Vote recorded!", Toast.LENGTH_SHORT).show();

                                // Pass along the logged-in user context to your engine calculation
                                calculateAndLogStatus(currentStallId, currentStallName, loggedInUserId);
                            }
                        });
            }
        });

        return view;
    }

    /**
     * Feature: Crowd Status Calculation Logic
     * Pulls reports from the last 30 minutes, computes majority trend, and logs to "Notifications"
     */
    private void calculateAndLogStatus(final String foodId, final String stallName, final String activeUserId) {
        long thirtyMinutesAgo = System.currentTimeMillis() - (30 * 60 * 1000);
        Timestamp timeLimit = new Timestamp(new java.util.Date(thirtyMinutesAgo));

        // Listen to strict lowercase collection name matching specs
        firestoreDb.collection("crowd_reports")
                .whereEqualTo("foodId", foodId)
                .whereGreaterThan("timestamp", timeLimit)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        int lowCount = 0, modCount = 0, highCount = 0;

                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            String vote = doc.getString("crowdLevel");
                            if ("High".equals(vote)) highCount++;
                            else if ("Moderate".equals(vote)) modCount++;
                            else lowCount++;
                        }

                        final String finalCalculatedStatus;
                        if (highCount >= modCount && highCount >= lowCount && highCount > 0) {
                            finalCalculatedStatus = "High";
                        } else if (modCount >= lowCount && modCount > 0) {
                            finalCalculatedStatus = "Moderate";
                        } else {
                            finalCalculatedStatus = "Low";
                        }

                        // Write strict lowercase collection log matching team specs
                        Map<String, Object> systemAlert = new HashMap<>();
                        systemAlert.put("foodId", foodId);
                        systemAlert.put("userId", activeUserId); // Keeps full transactional history tracked
                        systemAlert.put("crowdLevel", finalCalculatedStatus);
                        systemAlert.put("alertMessage", finalCalculatedStatus.equals("High") ?
                                "🚨 AVOID LINES: " + stallName + " is heavily PACKED right now! Expect long delays." :
                                "🟢 STATUS UPDATE: " + stallName + " traffic is currently running " + finalCalculatedStatus.toLowerCase() + ".");
                        systemAlert.put("timestamp", Timestamp.now());
                        systemAlert.put("latitude", 3.0697);
                        systemAlert.put("longitude", 101.5036);

                        firestoreDb.collection("notifications") // Strict naming compliance
                                .add(systemAlert)
                                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                                    @Override
                                    public void onSuccess(DocumentReference docRef) {
                                        if ("High".equals(finalCalculatedStatus) && notificationHelper != null) {
                                            notificationHelper.sendCrowdAlertNotification(
                                                    "High Crowd Warning! 🚨",
                                                    stallName + " is highly congested."
                                            );
                                        }

                                        if (getActivity() != null) {
                                            getActivity().getSupportFragmentManager().popBackStack();
                                        }
                                    }
                                });
                    }
                });
    }
}