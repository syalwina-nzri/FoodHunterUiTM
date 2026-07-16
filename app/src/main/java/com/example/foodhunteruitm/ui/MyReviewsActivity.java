package com.example.foodhunteruitm.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.Review;
import com.example.foodhunteruitm.utils.DataManager;
import com.example.foodhunteruitm.utils.LocationManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MyReviewsActivity extends AppCompatActivity {

    private static final String TAG = "MyReviewsActivity";

    private ImageView ivBack;
    private RecyclerView rvReviews;
    private TextView tvNoReviews;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private List<Review> reviewList;
    private ReviewAdapter adapter;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reviews);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            currentUserId = user.getUid();
        }

        initViews();
        setupListeners();
        loadMyReviews();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        rvReviews = findViewById(R.id.rvReviews);
        tvNoReviews = findViewById(R.id.tvNoReviews);

        rvReviews.setLayoutManager(new LinearLayoutManager(this));
        reviewList = new ArrayList<>();
        adapter = new ReviewAdapter(reviewList);
        rvReviews.setAdapter(adapter);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());
    }

    private void loadMyReviews() {
        if (currentUserId == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        firestore.collection("reviews")
                .whereEqualTo("userId", currentUserId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        tvNoReviews.setVisibility(View.VISIBLE);
                        rvReviews.setVisibility(View.GONE);
                        return;
                    }

                    tvNoReviews.setVisibility(View.GONE);
                    rvReviews.setVisibility(View.VISIBLE);
                    reviewList.clear();

                    for (com.google.firebase.firestore.QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Review review = document.toObject(Review.class);
                            if (review.getReviewId() == null || review.getReviewId().isEmpty()) {
                                review.setReviewId(document.getId());
                            }
                            reviewList.add(review);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing review: " + e.getMessage());
                        }
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading reviews: " + e.getMessage());
                    Toast.makeText(this, "Failed to load reviews", Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================================
    // ✅ DELETE REVIEW
    // ============================================================

    private void deleteReview(Review review, int position) {
        String reviewId = review.getReviewId();
        String stallId = review.getStallId();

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

                    // Remove from local list
                    reviewList.remove(position);
                    adapter.notifyItemRemoved(position);

                    if (reviewList.isEmpty()) {
                        tvNoReviews.setVisibility(View.VISIBLE);
                        rvReviews.setVisibility(View.GONE);
                    }

                    recalculateStallRating(stallId);

                    Toast.makeText(this, "✅ Review deleted successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete review: " + e.getMessage());
                    Toast.makeText(this, "Failed to delete review: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================================
    // ✅ RECALCULATE STALL RATING AFTER DELETION - FIXED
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

                                // ✅ Refresh DataManager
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
    // ✅ REFRESH DATA MANAGER
    // ============================================================

    private void refreshDataManager() {
        LocationManager locationManager = LocationManager.getInstance(this);
        double lat = locationManager.getCurrentLatitude();
        double lng = locationManager.getCurrentLongitude();

        DataManager dataManager = DataManager.getInstance(this);
        dataManager.refreshData(lat, lng, new DataManager.DataLoadListener() {
            @Override
            public void onDataLoaded(List<com.example.foodhunteruitm.models.FoodStallItem> stalls) {
                Log.d(TAG, "✅ DataManager refreshed! Total stalls: " + stalls.size());
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to refresh DataManager: " + error);
            }
        });
    }

    // ============================================================
    // ✅ SHOW DELETE CONFIRMATION DIALOG
    // ============================================================

    private void showDeleteConfirmationDialog(Review review, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Review")
                .setMessage("Are you sure you want to delete this review?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteReview(review, position);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ============================================================
    // ✅ INNER ADAPTER CLASS
    // ============================================================

    private class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ViewHolder> {

        private List<Review> reviews;

        public ReviewAdapter(List<Review> reviews) {
            this.reviews = reviews;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_review, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Review review = reviews.get(position);

            String userName = review.getUserName() != null ? review.getUserName() : "User";
            holder.tvUserName.setText(userName);

            if (!userName.isEmpty()) {
                String[] parts = userName.split(" ");
                String initials = "";
                if (parts.length >= 2) {
                    initials = parts[0].substring(0, 1) + parts[1].substring(0, 1);
                } else {
                    initials = userName.substring(0, Math.min(2, userName.length()));
                }
                holder.tvUserInitials.setText(initials.toUpperCase());
            }

            holder.tvReviewComment.setText(review.getComment() != null ? review.getComment() : "");

            if (review.getTimestamp() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault());
                holder.tvReviewTime.setText(sdf.format(review.getTimestamp().toDate()));
            } else {
                holder.tvReviewTime.setText("Just now");
            }

            holder.starsContainer.removeAllViews();
            int rating = review.getRating();
            for (int i = 0; i < 5; i++) {
                ImageView star = new ImageView(holder.itemView.getContext());
                star.setLayoutParams(new LinearLayout.LayoutParams(16, 16));
                star.setPadding(1, 1, 1, 1);
                star.setImageResource(i < rating ? R.drawable.ic_star_filled : R.drawable.ic_star_empty);
                holder.starsContainer.addView(star);
            }

            String photoUrl = review.getPhotoUrl();
            if (photoUrl != null && !photoUrl.isEmpty()) {
                holder.ivReviewPhoto.setVisibility(View.VISIBLE);
                Glide.with(MyReviewsActivity.this)
                        .load(photoUrl)
                        .placeholder(R.drawable.ic_image_placeholder)
                        .error(R.drawable.ic_image_placeholder)
                        .centerCrop()
                        .into(holder.ivReviewPhoto);
            } else {
                holder.ivReviewPhoto.setVisibility(View.GONE);
            }

            // ✅ Delete button - Always visible in My Reviews
            holder.ivDeleteReview.setVisibility(View.VISIBLE);
            holder.ivDeleteReview.setOnClickListener(v -> {
                showDeleteConfirmationDialog(review, position);
            });
        }

        @Override
        public int getItemCount() {
            return reviews.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvUserInitials, tvUserName, tvReviewTime, tvReviewComment;
            LinearLayout starsContainer;
            ImageView ivReviewPhoto, ivDeleteReview;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvUserInitials = itemView.findViewById(R.id.tvUserInitials);
                tvUserName = itemView.findViewById(R.id.tvUserName);
                tvReviewTime = itemView.findViewById(R.id.tvReviewTime);
                tvReviewComment = itemView.findViewById(R.id.tvReviewComment);
                starsContainer = itemView.findViewById(R.id.starsContainer);
                ivReviewPhoto = itemView.findViewById(R.id.ivReviewPhoto);
                ivDeleteReview = itemView.findViewById(R.id.ivDeleteReview);
            }
        }
    }
}