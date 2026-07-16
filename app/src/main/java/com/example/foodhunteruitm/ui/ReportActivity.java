package com.example.foodhunteruitm.ui;

import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.utils.DataManager;
import com.example.foodhunteruitm.utils.LocationManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportActivity extends AppCompatActivity {

    private static final String TAG = "ReportActivity";

    // ===== VIEWS =====
    private ImageView ivBack;
    private ImageView ivStallImage;
    private TextView tvStallName, tvStallLocation;
    private LinearLayout llLowCrowd, llModerateCrowd, llHighCrowd;
    private ImageView ivLowCheck, ivModerateCheck, ivHighCheck;
    private TextView tvLowLabel, tvModerateLabel, tvHighLabel;
    private EditText etNote;
    private Button btnSubmit;
    private FrameLayout flSuccessOverlay;

    // ===== DATA =====
    private FoodStallItem stall;
    private String selectedCrowd = null;
    private int selectedCrowdScore = 0;

    // ===== FIREBASE =====
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        initViews();
        loadData();
        setupListeners();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        ivStallImage = findViewById(R.id.ivStallImage);
        tvStallName = findViewById(R.id.tvStallName);
        tvStallLocation = findViewById(R.id.tvStallLocation);

        llLowCrowd = findViewById(R.id.llLowCrowd);
        llModerateCrowd = findViewById(R.id.llModerateCrowd);
        llHighCrowd = findViewById(R.id.llHighCrowd);

        ivLowCheck = findViewById(R.id.ivLowCheck);
        ivModerateCheck = findViewById(R.id.ivModerateCheck);
        ivHighCheck = findViewById(R.id.ivHighCheck);

        tvLowLabel = findViewById(R.id.tvLowLabel);
        tvModerateLabel = findViewById(R.id.tvModerateLabel);
        tvHighLabel = findViewById(R.id.tvHighLabel);

        etNote = findViewById(R.id.etNote);
        btnSubmit = findViewById(R.id.btnSubmit);
        flSuccessOverlay = findViewById(R.id.flSuccessOverlay);
    }

    private void loadData() {
        stall = (FoodStallItem) getIntent().getSerializableExtra("stall");
        if (stall == null) {
            Toast.makeText(this, "No stall data found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvStallName.setText(stall.getName());
        tvStallLocation.setText(stall.getLocation());
        loadStallImage();
    }

    private void loadStallImage() {
        if (stall == null || ivStallImage == null) return;

        String imageUrl = stall.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.stall_image_placeholder)
                    .error(R.drawable.stall_image_placeholder)
                    .centerCrop()
                    .into(ivStallImage);
        } else {
            ivStallImage.setImageResource(R.drawable.stall_image_placeholder);
        }
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());

        llLowCrowd.setOnClickListener(v -> selectCrowd("low", 1));
        llModerateCrowd.setOnClickListener(v -> selectCrowd("moderate", 2));
        llHighCrowd.setOnClickListener(v -> selectCrowd("high", 3));

        btnSubmit.setOnClickListener(v -> submitReport());
    }

    private void selectCrowd(String crowd, int score) {
        selectedCrowd = crowd;
        selectedCrowdScore = score;

        resetOptions();

        if ("low".equals(crowd)) {
            llLowCrowd.setBackgroundResource(R.drawable.crowd_option_selected_low);
            ivLowCheck.setVisibility(View.VISIBLE);
            tvLowLabel.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
        } else if ("moderate".equals(crowd)) {
            llModerateCrowd.setBackgroundResource(R.drawable.crowd_option_selected_moderate);
            ivModerateCheck.setVisibility(View.VISIBLE);
            tvModerateLabel.setTextColor(ContextCompat.getColor(this, android.R.color.holo_orange_dark));
        } else if ("high".equals(crowd)) {
            llHighCrowd.setBackgroundResource(R.drawable.crowd_option_selected_high);
            ivHighCheck.setVisibility(View.VISIBLE);
            tvHighLabel.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
        }
    }

    private void resetOptions() {
        llLowCrowd.setBackgroundResource(R.drawable.crowd_option_bg);
        llModerateCrowd.setBackgroundResource(R.drawable.crowd_option_bg);
        llHighCrowd.setBackgroundResource(R.drawable.crowd_option_bg);

        ivLowCheck.setVisibility(View.GONE);
        ivModerateCheck.setVisibility(View.GONE);
        ivHighCheck.setVisibility(View.GONE);

        tvLowLabel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        tvModerateLabel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        tvHighLabel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
    }

    // ============================================================
    // ✅ SUBMIT CROWD REPORT
    // ============================================================

    private void submitReport() {
        if (selectedCrowd == null) {
            Toast.makeText(this, "Please select a crowd level", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        String userId = user.getUid();
        String userName = user.getDisplayName() != null ? user.getDisplayName() : "User";

        // ✅ First, check if this stall exists in Firestore
        checkAndSaveStallToFirestore(userId, userName);
    }

    // ============================================================
    // ✅ CHECK AND SAVE STALL TO FIRESTORE IF NOT EXISTS
    // ============================================================

    private void checkAndSaveStallToFirestore(String userId, String userName) {
        String stallId = stall.getId();

        // Check if stall exists in food_stalls collection
        firestore.collection("food_stalls")
                .document(stallId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (!documentSnapshot.exists()) {
                        // ✅ Stall doesn't exist in Firestore - Save it
                        Log.d(TAG, "Stall not found in Firestore, saving: " + stall.getName());
                        saveStallToFirestore(userId, userName);
                    } else {
                        // ✅ Stall exists - just save the report
                        Log.d(TAG, "Stall found in Firestore: " + stall.getName());
                        saveCrowdReport(userId, userName);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to check stall existence: " + e.getMessage());
                    // Try to save stall anyway
                    saveStallToFirestore(userId, userName);
                });
    }

    // ============================================================
    // ✅ SAVE STALL TO FIRESTORE (For API stalls)
    // ============================================================

    private void saveStallToFirestore(String userId, String userName) {
        Log.d(TAG, "Saving API stall to Firestore: " + stall.getName());

        String stallId = stall.getId();

        // ✅ Create a stall document in Firestore using the stall's ID
        Map<String, Object> stallData = new HashMap<>();
        stallData.put("stallId", stallId);
        stallData.put("stallName", stall.getName());
        stallData.put("location", stall.getLocation() != null ? stall.getLocation() : "Unknown");
        stallData.put("priceRange", stall.getPrice() != null ? stall.getPrice() : "N/A");
        stallData.put("operatingHours", stall.getOpeningHours() != null ? stall.getOpeningHours() : "Unknown");
        stallData.put("description", "From Google Places API");
        stallData.put("imageUrl", stall.getImageUrl() != null ? stall.getImageUrl() : "");
        stallData.put("latitude", stall.getLatitude());
        stallData.put("longitude", stall.getLongitude());
        stallData.put("crowdLevel", "low"); // Default
        stallData.put("rating", stall.getRating() > 0 ? stall.getRating() : 0);
        stallData.put("reviewCount", stall.getReviewCount() > 0 ? stall.getReviewCount() : 0);
        stallData.put("addedBy", userId);
        stallData.put("timestamp", FieldValue.serverTimestamp());
        stallData.put("isFromGoogleAPI", true);
        stallData.put("tags", new ArrayList<>());

        // ✅ Use the stall ID as the document ID (prevents duplicates)
        firestore.collection("food_stalls")
                .document(stallId)
                .set(stallData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ API stall saved to Firestore: " + stall.getName());
                    // Now save the crowd report
                    saveCrowdReport(userId, userName);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save API stall: " + e.getMessage());
                    // Still try to save report
                    saveCrowdReport(userId, userName);
                });
    }

    // ============================================================
    // ✅ SAVE CROWD REPORT
    // ============================================================

    private void saveCrowdReport(String userId, String userName) {
        Map<String, Object> report = new HashMap<>();
        report.put("userId", userId);
        report.put("userName", userName);
        report.put("stallId", stall.getId());
        report.put("stallName", stall.getName());
        report.put("crowdLevel", selectedCrowd);
        report.put("crowdScore", selectedCrowdScore);
        report.put("timestamp", FieldValue.serverTimestamp());
        report.put("note", etNote.getText().toString().trim());

        Log.d(TAG, "📝 Saving report: " + report.toString());

        firestore.collection("crowd_reports")
                .add(report)
                .addOnSuccessListener(documentReference -> {
                    documentReference.update("reportId", documentReference.getId())
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "✅ Report saved! ID: " + documentReference.getId());
                                // ✅ Update the stall's crowd level
                                updateStallCrowdLevel(stall.getId());
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to update reportId: " + e.getMessage());
                                updateStallCrowdLevel(stall.getId());
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save report: " + e.getMessage());
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Report");
                    Toast.makeText(this, "Failed to save report: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================================
    // ✅ UPDATE STALL CROWD LEVEL - Weighted Average
    // ============================================================

    private void updateStallCrowdLevel(String stallId) {
        firestore.collection("crowd_reports")
                .whereEqualTo("stallId", stallId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int totalScore = 0;
                    int reportCount = 0;

                    Log.d(TAG, "📊 Found " + queryDocumentSnapshots.size() + " reports for stall: " + stallId);

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Long scoreLong = document.getLong("crowdScore");
                        if (scoreLong != null) {
                            totalScore += scoreLong.intValue();
                            reportCount++;
                            Log.d(TAG, "   Score from crowdScore: " + scoreLong.intValue());
                        } else {
                            // Infer from crowdLevel if crowdScore is missing
                            String level = document.getString("crowdLevel");
                            if (level != null) {
                                int inferredScore = 0;
                                if ("low".equals(level)) inferredScore = 1;
                                else if ("moderate".equals(level)) inferredScore = 2;
                                else if ("high".equals(level)) inferredScore = 3;
                                if (inferredScore > 0) {
                                    totalScore += inferredScore;
                                    reportCount++;
                                    Log.d(TAG, "   Inferred score from crowdLevel: " + inferredScore);
                                }
                            }
                        }
                    }

                    if (reportCount == 0) {
                        Log.d(TAG, "⚠️ No reports found, keeping current crowd level");
                        showSuccess();
                        return;
                    }

                    // ✅ Calculate weighted average
                    double averageScore = (double) totalScore / reportCount;
                    Log.d(TAG, "📊 Average score: " + averageScore + " from " + reportCount + " reports");

                    // ✅ Determine crowd level based on average score
                    String newCrowdLevel;
                    if (averageScore < 1.5) {
                        newCrowdLevel = "low";
                    } else if (averageScore < 2.5) {
                        newCrowdLevel = "moderate";
                    } else {
                        newCrowdLevel = "high";
                    }

                    Log.d(TAG, "📊 New crowd level: " + newCrowdLevel);

                    // ✅ Update local stall data immediately (optimistic update)
                    updateLocalStallCrowd(newCrowdLevel);

                    // ✅ Update stall document
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("crowdLevel", newCrowdLevel);

                    firestore.collection("food_stalls")
                            .document(stallId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "✅ Stall crowd level updated to: " + newCrowdLevel);
                                refreshDataManager();
                                showSuccess();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to update crowd level: " + e.getMessage());
                                // Try to create/set the document if update fails
                                createStallWithCrowdLevel(stallId, newCrowdLevel);
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to get crowd reports: " + e.getMessage());
                    showSuccess();
                });
    }

    // ============================================================
    // ✅ CREATE STALL WITH CROWD LEVEL (If update fails)
    // ============================================================

    private void createStallWithCrowdLevel(String stallId, String crowdLevel) {
        Map<String, Object> stallData = new HashMap<>();
        stallData.put("stallId", stallId);
        stallData.put("stallName", stall.getName());
        stallData.put("location", stall.getLocation() != null ? stall.getLocation() : "Unknown");
        stallData.put("crowdLevel", crowdLevel);
        stallData.put("timestamp", FieldValue.serverTimestamp());
        stallData.put("isFromGoogleAPI", true);

        firestore.collection("food_stalls")
                .document(stallId)
                .set(stallData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Stall created with crowd level: " + crowdLevel);
                    refreshDataManager();
                    showSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to create stall: " + e.getMessage());
                    showSuccess();
                });
    }

    // ============================================================
    // ✅ OPTIMISTIC UPDATE - Update local data immediately
    // ============================================================

    private void updateLocalStallCrowd(String newCrowdLevel) {
        if (stall != null) {
            stall.setCrowd(newCrowdLevel);
            Log.d(TAG, "✅ Local stall crowd updated: " + newCrowdLevel);
        }
    }

    // ============================================================
    // ✅ REFRESH DATA MANAGER
    // ============================================================

    private void refreshDataManager() {
        LocationManager locationManager = LocationManager.getInstance(this);
        double lat = locationManager.getCurrentLatitude();
        double lng = locationManager.getCurrentLongitude();

        DataManager dataManager = DataManager.getInstance(this);
        dataManager.refreshData(lat, lng, new DataManager.DataLoadListener() {
            @Override
            public void onDataLoaded(List<FoodStallItem> stalls) {
                Log.d(TAG, "✅ DataManager refreshed! Total stalls: " + stalls.size());
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to refresh DataManager: " + error);
            }
        });
    }

    // ============================================================
    // SHOW SUCCESS
    // ============================================================

    private void showSuccess() {
        flSuccessOverlay.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                flSuccessOverlay.setVisibility(View.GONE);
                btnSubmit.setEnabled(true);
                btnSubmit.setText("Submit Report");
                Toast.makeText(ReportActivity.this, "✅ Report submitted successfully!", Toast.LENGTH_LONG).show();
                finish();
            }
        }, 2000);
    }
}