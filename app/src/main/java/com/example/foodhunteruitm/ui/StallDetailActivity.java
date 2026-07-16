package com.example.foodhunteruitm.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.models.Review;
import com.example.foodhunteruitm.utils.DataManager;
import com.example.foodhunteruitm.utils.LocationManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StallDetailActivity extends AppCompatActivity {

    private static final String TAG = "StallDetail";

    // ===== VIEWS =====
    private ImageView ivCoverImage;
    private ImageButton btnBack;
    private TextView tvCrowdBadge, tvStallName, tvLocation, tvRating, tvReviewCount;
    private TextView tvPrice, tvHours, tvCrowdEmoji, tvCrowdStatus, tvCrowdUpdated;
    private TextView tvOpenStatus;
    private View barLow, barModerate, barHigh;
    private Button btnUpdateCrowd, btnNavigate;
    private TextView tabOverview, tabReviews;
    private FrameLayout flTabContent;

    // ===== DATA =====
    private FoodStallItem stall;

    // ===== FIREBASE =====
    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stall_detail);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initViews();
        loadData();
        setupListeners();
        updateUI();
        showOverviewTab();
    }

    private void initViews() {
        ivCoverImage = findViewById(R.id.ivCoverImage);
        btnBack = findViewById(R.id.btnBack);
        tvCrowdBadge = findViewById(R.id.tvCrowdBadge);
        tvStallName = findViewById(R.id.tvStallName);
        tvLocation = findViewById(R.id.tvLocation);
        tvRating = findViewById(R.id.tvRating);
        tvReviewCount = findViewById(R.id.tvReviewCount);
        tvPrice = findViewById(R.id.tvPrice);
        tvHours = findViewById(R.id.tvHours);
        tvCrowdEmoji = findViewById(R.id.tvCrowdEmoji);
        tvCrowdStatus = findViewById(R.id.tvCrowdStatus);
        tvCrowdUpdated = findViewById(R.id.tvCrowdUpdated);
        tvOpenStatus = findViewById(R.id.tvOpenStatus);
        barLow = findViewById(R.id.barLow);
        barModerate = findViewById(R.id.barModerate);
        barHigh = findViewById(R.id.barHigh);
        btnUpdateCrowd = findViewById(R.id.btnUpdateCrowd);
        btnNavigate = findViewById(R.id.btnNavigate);
        tabOverview = findViewById(R.id.tabOverview);
        tabReviews = findViewById(R.id.tabReviews);
        flTabContent = findViewById(R.id.flTabContent);
    }

    private void loadData() {
        stall = (FoodStallItem) getIntent().getSerializableExtra("stall");
        if (stall == null) {
            Toast.makeText(this, "No stall data found", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnUpdateCrowd.setOnClickListener(v -> {
            if (stall != null) {
                Intent intent = new Intent(StallDetailActivity.this, ReportActivity.class);
                intent.putExtra("stall", stall);
                startActivity(intent);
            } else {
                Toast.makeText(this, "No stall data available", Toast.LENGTH_SHORT).show();
            }
        });

        btnNavigate.setOnClickListener(v -> {
            if (stall != null) {
                openGoogleMapsNavigation(stall);
            } else {
                Toast.makeText(StallDetailActivity.this, "No stall data available", Toast.LENGTH_SHORT).show();
            }
        });

        tabOverview.setOnClickListener(v -> showOverviewTab());
        tabReviews.setOnClickListener(v -> showReviewsTab());
    }

    private void openGoogleMapsNavigation(FoodStallItem stall) {
        try {
            double lat = stall.getLatitude();
            double lng = stall.getLongitude();

            if (lat != 0 && lng != 0) {
                Uri gmmIntentUri = Uri.parse("google.navigation:q=" + lat + "," + lng);
                Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
                mapIntent.setPackage("com.google.android.apps.maps");

                if (mapIntent.resolveActivity(getPackageManager()) != null) {
                    startActivity(mapIntent);
                } else {
                    openGoogleMapsFallback(stall.getName() + " " + stall.getLocation());
                }
            } else {
                openGoogleMapsFallback(stall.getName() + " " + stall.getLocation());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening Google Maps: " + e.getMessage());
            Toast.makeText(this, "Error opening Google Maps: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openGoogleMapsFallback(String query) {
        try {
            String encodedQuery = Uri.encode(query);
            Uri gmmIntentUri = Uri.parse("geo:0,0?q=" + encodedQuery);
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");

            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + encodedQuery);
                Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
                startActivity(webIntent);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening Google Maps fallback: " + e.getMessage());
            Toast.makeText(this, "Error opening Google Maps: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // UPDATE UI
    // ============================================================

    private void updateUI() {
        if (stall == null) return;

        tvStallName.setText(stall.getName());
        tvLocation.setText(stall.getLocation() + " · " + stall.getDistance());

        double rating = stall.getRating();
        int reviewCount = stall.getReviewCount();

        if (rating > 0 && reviewCount > 0) {
            tvRating.setText(String.format("%.1f", rating));
            tvReviewCount.setText(reviewCount + " reviews");
        } else if (reviewCount > 0 && rating == 0) {
            tvRating.setText("N/A");
            tvReviewCount.setText(reviewCount + " reviews");
        } else {
            tvRating.setText("N/A");
            tvReviewCount.setText("No reviews yet");
        }

        tvPrice.setText(stall.getPrice());

        String hours = stall.getOpeningHours();
        tvHours.setText(hours != null && !hours.isEmpty() && !hours.equals("Unknown") ? hours : "Hours not available");

        tvOpenStatus.setText(stall.isOpen() ? "Open now" : "Closed");
        tvOpenStatus.setTextColor(ContextCompat.getColor(this,
                stall.isOpen() ? android.R.color.holo_green_dark : android.R.color.holo_red_dark));

        loadStallImage();
        updateCrowdUI(stall.getCrowd());
    }

    private void loadStallImage() {
        String imageUrl = stall.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_restaurant_placeholder)
                    .error(R.drawable.ic_restaurant_placeholder)
                    .centerCrop()
                    .into(ivCoverImage);
        } else {
            ivCoverImage.setImageResource(R.drawable.ic_restaurant_placeholder);
        }
    }

    private void updateCrowdUI(String crowd) {
        int grayColor = ContextCompat.getColor(this, R.color.gray_300);
        int greenColor = ContextCompat.getColor(this, android.R.color.holo_green_dark);
        int orangeColor = ContextCompat.getColor(this, android.R.color.holo_orange_dark);
        int redColor = ContextCompat.getColor(this, android.R.color.holo_red_dark);

        barLow.getLayoutParams().height = 12;
        barModerate.getLayoutParams().height = 20;
        barHigh.getLayoutParams().height = 32;
        barLow.requestLayout();
        barModerate.requestLayout();
        barHigh.requestLayout();

        if ("low".equals(crowd)) {
            barLow.setBackgroundColor(greenColor);
            barModerate.setBackgroundColor(grayColor);
            barHigh.setBackgroundColor(grayColor);
            tvCrowdBadge.setText("Low Crowd");
            tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_low);
            tvCrowdBadge.setTextColor(greenColor);
            tvCrowdEmoji.setText("😊");
            tvCrowdStatus.setText("Low Crowd");
            tvCrowdStatus.setTextColor(greenColor);
            tvCrowdUpdated.setText("Updated 3 min ago");
            btnUpdateCrowd.setTextColor(greenColor);
            btnUpdateCrowd.setBackgroundResource(R.drawable.update_crowd_button_green);

        } else if ("moderate".equals(crowd)) {
            barLow.setBackgroundColor(grayColor);
            barModerate.setBackgroundColor(orangeColor);
            barHigh.setBackgroundColor(grayColor);
            tvCrowdBadge.setText("Moderate");
            tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_moderate);
            tvCrowdBadge.setTextColor(orangeColor);
            tvCrowdEmoji.setText("😐");
            tvCrowdStatus.setText("Moderate");
            tvCrowdStatus.setTextColor(orangeColor);
            tvCrowdUpdated.setText("Updated 5 min ago");
            btnUpdateCrowd.setTextColor(orangeColor);
            btnUpdateCrowd.setBackgroundResource(R.drawable.update_crowd_button_orange);

        } else if ("high".equals(crowd)) {
            barLow.setBackgroundColor(grayColor);
            barModerate.setBackgroundColor(grayColor);
            barHigh.setBackgroundColor(redColor);
            tvCrowdBadge.setText("High Crowd");
            tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_high);
            tvCrowdBadge.setTextColor(redColor);
            tvCrowdEmoji.setText("😰");
            tvCrowdStatus.setText("High Crowd");
            tvCrowdStatus.setTextColor(redColor);
            tvCrowdUpdated.setText("Updated 2 min ago");
            btnUpdateCrowd.setTextColor(redColor);
            btnUpdateCrowd.setBackgroundResource(R.drawable.update_crowd_button_red);
        }
    }

    // ============================================================
    // OVERVIEW TAB - WITH TAGS
    // ============================================================

    private void showOverviewTab() {
        tabOverview.setTextColor(ContextCompat.getColor(this, R.color.primary));
        tabOverview.setBackgroundResource(R.drawable.tab_indicator_selected);
        tabReviews.setTextColor(ContextCompat.getColor(this, R.color.tab_inactive));
        tabReviews.setBackgroundResource(R.drawable.tab_indicator_normal);

        View overviewView = getLayoutInflater().inflate(R.layout.stall_overview, null);
        TextView tvLocation = overviewView.findViewById(R.id.tvOverviewLocation);
        TextView tvHours = overviewView.findViewById(R.id.tvOverviewHours);
        TextView tvPrice = overviewView.findViewById(R.id.tvOverviewPrice);
        TextView tvDescription = overviewView.findViewById(R.id.tvOverviewDescription);
        LinearLayout tagsContainer = overviewView.findViewById(R.id.tagsContainer);

        if (stall != null) {
            tvLocation.setText(stall.getLocation());
            String hours = stall.getOpeningHours();
            tvHours.setText(hours != null && !hours.isEmpty() && !hours.equals("Unknown") ? hours : "Hours not available");
            tvPrice.setText(stall.getPrice());

            String description = stall.getDescription();
            if (description != null && !description.isEmpty()) {
                tvDescription.setText(description);
            } else {
                tvDescription.setText("No description available.");
            }

            displayTags(tagsContainer, stall);
        }

        flTabContent.removeAllViews();
        flTabContent.addView(overviewView);
    }

    private void displayTags(LinearLayout tagsContainer, FoodStallItem stall) {
        tagsContainer.removeAllViews();

        List<String> tags = stall.getTags();

        if (tags != null && !tags.isEmpty()) {
            for (String tag : tags) {
                TextView tagView = createTagView(tag);
                tagsContainer.addView(tagView);
            }
        } else {
            TextView tagView = createTagView("Food");
            tagsContainer.addView(tagView);
        }
    }

    private TextView createTagView(String tagText) {
        TextView tag = new TextView(this);
        tag.setText(tagText);
        tag.setPadding(16, 8, 16, 8);
        tag.setTextSize(11);
        tag.setTextColor(ContextCompat.getColor(this, R.color.white));

        int bgDrawable = R.drawable.tag_background;

        switch (tagText.toLowerCase()) {
            case "must try":
            case "popular":
            case "favorite":
                bgDrawable = R.drawable.tag_selected_red;
                break;
            case "affordable":
            case "good value":
            case "budget":
                bgDrawable = R.drawable.tag_selected_green;
                break;
            case "halal":
                bgDrawable = R.drawable.tag_selected_gold;
                break;
            case "friendly staff":
            case "service":
                bgDrawable = R.drawable.tag_selected_teal;
                break;
            case "sedap!":
            case "tasty":
                bgDrawable = R.drawable.tag_selected_purple;
                break;
            default:
                bgDrawable = R.drawable.tag_background;
                break;
        }

        tag.setBackgroundResource(bgDrawable);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 8, 8);
        tag.setLayoutParams(params);
        return tag;
    }

    // ============================================================
    // REVIEWS TAB
    // ============================================================

    private void showReviewsTab() {
        tabReviews.setTextColor(ContextCompat.getColor(this, R.color.primary));
        tabReviews.setBackgroundResource(R.drawable.tab_indicator_selected);
        tabOverview.setTextColor(ContextCompat.getColor(this, R.color.tab_inactive));
        tabOverview.setBackgroundResource(R.drawable.tab_indicator_normal);

        View reviewsView = getLayoutInflater().inflate(R.layout.stall_reviews, null);
        LinearLayout reviewsContainer = reviewsView.findViewById(R.id.reviewsContainer);
        TextView tvNoReviews = reviewsView.findViewById(R.id.tvNoReviews);

        if (stall != null) {
            loadReviewsFromFirestore(stall.getId(), reviewsContainer, tvNoReviews);
        } else {
            tvNoReviews.setText("No stall data available");
            tvNoReviews.setVisibility(View.VISIBLE);
        }

        Button btnWriteReview = reviewsView.findViewById(R.id.btnWriteReview);
        if (btnWriteReview != null) {
            btnWriteReview.setOnClickListener(v -> {
                if (stall != null) {
                    Intent intent = new Intent(StallDetailActivity.this, ReviewActivity.class);
                    intent.putExtra("stall", stall);
                    startActivity(intent);
                } else {
                    Toast.makeText(this, "No stall data available", Toast.LENGTH_SHORT).show();
                }
            });
        }

        flTabContent.removeAllViews();
        flTabContent.addView(reviewsView);
    }

    private void loadReviewsFromFirestore(String stallId, LinearLayout container, TextView tvNoReviews) {
        container.removeAllViews();

        firestore.collection("reviews")
                .whereEqualTo("stallId", stallId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int reviewCount = queryDocumentSnapshots.size();

                    runOnUiThread(() -> {
                        if (stall != null) {
                            stall.setReviewCount(reviewCount);
                            double rating = stall.getRating();
                            if (rating > 0 && reviewCount > 0) {
                                tvRating.setText(String.format("%.1f", rating));
                                tvReviewCount.setText(reviewCount + " reviews");
                            } else if (reviewCount > 0 && rating == 0) {
                                tvRating.setText("N/A");
                                tvReviewCount.setText(reviewCount + " reviews");
                            } else {
                                tvRating.setText("N/A");
                                tvReviewCount.setText("No reviews yet");
                            }
                            tabReviews.setText("Reviews (" + reviewCount + ")");
                        }
                    });

                    if (reviewCount == 0) {
                        tvNoReviews.setText("No reviews yet. Be the first!");
                        tvNoReviews.setVisibility(View.VISIBLE);
                        return;
                    }

                    tvNoReviews.setVisibility(View.GONE);
                    for (com.google.firebase.firestore.QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Review review = document.toObject(Review.class);
                            if (review.getReviewId() == null || review.getReviewId().isEmpty()) {
                                review.setReviewId(document.getId());
                            }
                            View reviewItemView = createReviewItemView(review);
                            container.addView(reviewItemView);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing review: " + e.getMessage());
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load reviews: " + e.getMessage());
                    tvNoReviews.setText("Failed to load reviews");
                    tvNoReviews.setVisibility(View.VISIBLE);
                });
    }

    // ============================================================
    // CREATE REVIEW ITEM VIEW - WITH DELETE FUNCTIONALITY
    // ============================================================

    private View createReviewItemView(Review review) {
        View view = getLayoutInflater().inflate(R.layout.item_review, null);

        TextView tvUserInitials = view.findViewById(R.id.tvUserInitials);
        TextView tvUserName = view.findViewById(R.id.tvUserName);
        TextView tvReviewTime = view.findViewById(R.id.tvReviewTime);
        TextView tvReviewComment = view.findViewById(R.id.tvReviewComment);
        LinearLayout starsContainer = view.findViewById(R.id.starsContainer);
        ImageView ivReviewPhoto = view.findViewById(R.id.ivReviewPhoto);
        ImageView ivDeleteReview = view.findViewById(R.id.ivDeleteReview);

        String userName = review.getUserName() != null ? review.getUserName() : "User";
        tvUserName.setText(userName);

        if (!userName.isEmpty()) {
            String[] parts = userName.split(" ");
            String initials = "";
            if (parts.length >= 2) {
                initials = parts[0].substring(0, 1) + parts[1].substring(0, 1);
            } else {
                initials = userName.substring(0, Math.min(2, userName.length()));
            }
            tvUserInitials.setText(initials.toUpperCase());
        }

        tvReviewComment.setText(review.getComment() != null ? review.getComment() : "");

        if (review.getTimestamp() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault());
            tvReviewTime.setText(sdf.format(review.getTimestamp().toDate()));
        } else {
            tvReviewTime.setText("Just now");
        }

        starsContainer.removeAllViews();
        int rating = review.getRating();
        for (int i = 0; i < 5; i++) {
            ImageView star = new ImageView(this);
            star.setLayoutParams(new LinearLayout.LayoutParams(16, 16));
            star.setPadding(1, 1, 1, 1);
            star.setImageResource(i < rating ? R.drawable.ic_star_filled : R.drawable.ic_star_empty);
            starsContainer.addView(star);
        }

        String photoUrl = review.getPhotoUrl();
        if (photoUrl != null && !photoUrl.isEmpty()) {
            ivReviewPhoto.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(photoUrl)
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .centerCrop()
                    .into(ivReviewPhoto);
        } else {
            ivReviewPhoto.setVisibility(View.GONE);
        }

        // Show delete button only for current user's reviews
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null && review.getUserId() != null && review.getUserId().equals(currentUser.getUid())) {
            ivDeleteReview.setVisibility(View.VISIBLE);
            ivDeleteReview.setOnClickListener(v -> {
                showDeleteConfirmationDialog(review);
            });
        } else {
            ivDeleteReview.setVisibility(View.GONE);
        }

        return view;
    }

    // ============================================================
    // SHOW DELETE CONFIRMATION DIALOG
    // ============================================================

    private void showDeleteConfirmationDialog(Review review) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Review")
                .setMessage("Are you sure you want to delete this review?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteReview(review);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ============================================================
    // DELETE REVIEW
    // ============================================================

    private void deleteReview(Review review) {
        String reviewId = review.getReviewId();
        if (reviewId == null || reviewId.isEmpty()) {
            Toast.makeText(this, "Error: Review ID not found", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Deleting review...", Toast.LENGTH_SHORT).show();

        firestore.collection("reviews")
                .document(reviewId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Review deleted: " + reviewId);

                    String stallId = review.getStallId();
                    if (stallId != null && !stallId.isEmpty()) {
                        firestore.collection("food_stalls")
                                .document(stallId)
                                .collection("reviews")
                                .document(reviewId)
                                .delete()
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Failed to delete from subcollection: " + e.getMessage());
                                });
                    }

                    recalculateStallRating(stallId);
                    refreshReviews();

                    Toast.makeText(this, "✅ Review deleted successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete review: " + e.getMessage());
                    Toast.makeText(this, "Failed to delete review: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================================
    // RECALCULATE STALL RATING AFTER DELETION - FIXED
    // ============================================================

    private void recalculateStallRating(String stallId) {
        if (stallId == null || stallId.isEmpty()) return;

        firestore.collection("reviews")
                .whereEqualTo("stallId", stallId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    // ✅ Use arrays as wrapper variables (mutable)
                    final double[] totalRating = {0};
                    final int[] reviewCount = {0};

                    for (com.google.firebase.firestore.QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Double rating = document.getDouble("rating");
                        if (rating != null) {
                            totalRating[0] += rating;
                            reviewCount[0]++;
                        }
                    }

                    // ✅ Create final variables for lambda
                    final double averageRating = reviewCount[0] > 0 ? totalRating[0] / reviewCount[0] : 0;
                    final int finalReviewCount = reviewCount[0];

                    Map<String, Object> updates = new HashMap<>();
                    updates.put("rating", averageRating);
                    updates.put("reviewCount", finalReviewCount);

                    firestore.collection("food_stalls")
                            .document(stallId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "✅ Stall rating updated: " + averageRating + " (" + finalReviewCount + " reviews)");

                                // Update local stall object
                                if (stall != null) {
                                    stall.setRating(averageRating);
                                    stall.setReviewCount(finalReviewCount);
                                    updateUI();
                                }

                                // Refresh DataManager
                                refreshDataManager();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to update stall rating: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to get reviews for recalculation: " + e.getMessage());
                });
    }

    // ============================================================
    // REFRESH DATA MANAGER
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
    // REFRESH REVIEWS
    // ============================================================

    private void refreshReviews() {
        if (stall != null) {
            // Reload the reviews tab
            showReviewsTab();
        }
    }
}