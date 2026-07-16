package com.example.foodhunteruitm.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.utils.DataManager;
import com.example.foodhunteruitm.utils.LocationManager;
import com.google.android.flexbox.FlexboxLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReviewActivity extends AppCompatActivity {

    private static final String TAG = "ReviewActivity";
    private static final int REQUEST_CAMERA = 1001;
    private static final int REQUEST_GALLERY = 1002;
    private static final int REQUEST_PERMISSION_CAMERA = 2001;
    private static final int REQUEST_PERMISSION_STORAGE = 2002;

    // ===== VIEWS =====
    private ImageView ivBack;
    private Spinner spinnerStall;
    private LinearLayout llStars;
    private ImageView[] stars = new ImageView[5];
    private TextView tvRatingLabel;
    private EditText etComment;
    private FlexboxLayout llTagsContainer;
    private LinearLayout llPhotoContainer;
    private LinearLayout btnCamera, btnGallery;
    private Button btnSubmit;
    private FrameLayout flSuccessOverlay;

    // ===== DATA =====
    private List<FoodStallItem> stalls;
    private FoodStallItem currentStall;
    private int selectedRating = 0;
    private List<String> selectedTags = new ArrayList<>();
    private boolean hasPhoto = false;
    private String currentPhotoPath;
    private Uri capturedImageUri;
    private Uri photoUri;

    // ===== FIREBASE =====
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private FirebaseStorage storage;

    // ===== TAG OPTIONS =====
    private final String[] TAG_OPTIONS = {
            "Must Try", "Good Value", "Halal", "Affordable",
            "Friendly Staff", "Sedap!", "Big Portion"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        currentStall = (FoodStallItem) getIntent().getSerializableExtra("stall");
        Log.d(TAG, "Received stall: " + (currentStall != null ? currentStall.getName() : "null"));

        initViews();
        loadData();
        setupListeners();
        setupTags();
        preSelectStall();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        spinnerStall = findViewById(R.id.spinnerStall);
        llStars = findViewById(R.id.llStars);
        tvRatingLabel = findViewById(R.id.tvRatingLabel);
        etComment = findViewById(R.id.etComment);
        llTagsContainer = findViewById(R.id.llTagsContainer);
        llPhotoContainer = findViewById(R.id.llPhotoContainer);
        btnCamera = findViewById(R.id.btnCamera);
        btnGallery = findViewById(R.id.btnGallery);
        btnSubmit = findViewById(R.id.btnSubmit);
        flSuccessOverlay = findViewById(R.id.flSuccessOverlay);

        stars[0] = findViewById(R.id.star1);
        stars[1] = findViewById(R.id.star2);
        stars[2] = findViewById(R.id.star3);
        stars[3] = findViewById(R.id.star4);
        stars[4] = findViewById(R.id.star5);
    }

    private void loadData() {
        stalls = new ArrayList<>();

        if (currentStall != null) {
            stalls.add(currentStall);
        }

        // Add sample stalls as fallback
        if (stalls.isEmpty()) {
            stalls.add(new FoodStallItem("1", "Warung Kak Ina", "Canteen Utama", "0.2 km", "RM 3 from", 4.7, 234, "low"));
            stalls.add(new FoodStallItem("2", "Station Mee Goreng", "Food Court Lvl 2", "0.3 km", "RM 4 from", 4.6, 156, "low"));
            stalls.add(new FoodStallItem("3", "Café Kolej Melati", "Kolej Melati", "0.4 km", "RM 5 from", 4.3, 89, "moderate"));
        }

        String[] stallNames = new String[stalls.size()];
        for (int i = 0; i < stalls.size(); i++) {
            stallNames[i] = stalls.get(i).getName();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, stallNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStall.setAdapter(adapter);
    }

    private void preSelectStall() {
        if (currentStall != null) {
            for (int i = 0; i < stalls.size(); i++) {
                if (stalls.get(i).getId().equals(currentStall.getId())) {
                    spinnerStall.setSelection(i);
                    Log.d(TAG, "Pre-selected stall: " + stalls.get(i).getName());
                    return;
                }
            }
        }
        spinnerStall.setSelection(0);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());

        spinnerStall.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (stalls != null && position < stalls.size()) {
                    currentStall = stalls.get(position);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        for (int i = 0; i < 5; i++) {
            final int starIndex = i;
            stars[i].setOnClickListener(v -> setRating(starIndex + 1));
            stars[i].setOnLongClickListener(v -> {
                setRating(0);
                return true;
            });
        }

        btnCamera.setOnClickListener(v -> {
            if (checkCameraPermission()) {
                openCamera();
            }
        });

        btnGallery.setOnClickListener(v -> {
            if (checkStoragePermission()) {
                openGallery();
            }
        });

        btnSubmit.setOnClickListener(v -> submitReview());
    }

    // ============================================================
    // PERMISSION METHODS
    // ============================================================

    private boolean checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_PERMISSION_CAMERA);
            return false;
        }
        return true;
    }

    private boolean checkStoragePermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_PERMISSION_STORAGE);
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_PERMISSION_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQUEST_PERMISSION_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                Toast.makeText(this, "Storage permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ============================================================
    // CAMERA & GALLERY METHODS
    // ============================================================

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            try {
                File photoFile = createImageFile();
                if (photoFile != null) {
                    Uri photoURI = FileProvider.getUriForFile(this,
                            getPackageName() + ".fileprovider",
                            photoFile);
                    capturedImageUri = photoURI;
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                    startActivityForResult(takePictureIntent, REQUEST_CAMERA);
                }
            } catch (IOException ex) {
                Toast.makeText(this, "Error creating image file", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void openGallery() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryIntent.setType("image/*");
        startActivityForResult(galleryIntent, REQUEST_GALLERY);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_CAMERA) {
                if (capturedImageUri != null) {
                    photoUri = capturedImageUri;
                    addPhotoFromUri(capturedImageUri);
                }
            } else if (requestCode == REQUEST_GALLERY) {
                if (data != null && data.getData() != null) {
                    photoUri = data.getData();
                    addPhotoFromUri(data.getData());
                }
            }
        } else {
            Toast.makeText(this, "Cancelled", Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // PHOTO METHODS
    // ============================================================

    private void addPhotoFromUri(Uri imageUri) {
        if (hasPhoto) {
            Toast.makeText(this, "Photo already added", Toast.LENGTH_SHORT).show();
            return;
        }

        hasPhoto = true;
        llPhotoContainer.removeAllViews();

        View photoView = getLayoutInflater().inflate(R.layout.item_photo_preview, null);
        ImageView ivPhoto = photoView.findViewById(R.id.ivPhoto);
        ImageView ivRemovePhoto = photoView.findViewById(R.id.ivRemovePhoto);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(72, 72);
        params.setMargins(0, 0, 8, 0);
        photoView.setLayoutParams(params);

        ivPhoto.setImageURI(imageUri);

        ivRemovePhoto.setOnClickListener(v -> {
            llPhotoContainer.removeAllViews();
            hasPhoto = false;
            addPhotoButtons();
            checkSubmitEnabled();
        });

        llPhotoContainer.addView(photoView);
        checkSubmitEnabled();
    }

    private void addPhotoButtons() {
        // Camera button
        LinearLayout newCameraBtn = new LinearLayout(this);
        newCameraBtn.setOrientation(LinearLayout.VERTICAL);
        newCameraBtn.setGravity(android.view.Gravity.CENTER);
        newCameraBtn.setBackgroundResource(R.drawable.photo_button_bg);
        newCameraBtn.setClickable(true);
        newCameraBtn.setFocusable(true);
        LinearLayout.LayoutParams cameraParams = new LinearLayout.LayoutParams(72, 72);
        cameraParams.setMargins(0, 0, 8, 0);
        newCameraBtn.setLayoutParams(cameraParams);
        newCameraBtn.setPadding(8, 8, 8, 8);

        ImageView cameraIcon = new ImageView(this);
        cameraIcon.setImageResource(R.drawable.ic_camera);
        cameraIcon.setLayoutParams(new LinearLayout.LayoutParams(20, 20));
        newCameraBtn.addView(cameraIcon);

        TextView cameraText = new TextView(this);
        cameraText.setText("Camera");
        cameraText.setTextSize(9);
        cameraText.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        newCameraBtn.addView(cameraText);

        newCameraBtn.setOnClickListener(v -> {
            if (checkCameraPermission()) {
                openCamera();
            }
        });
        llPhotoContainer.addView(newCameraBtn);

        // Gallery button
        LinearLayout newGalleryBtn = new LinearLayout(this);
        newGalleryBtn.setOrientation(LinearLayout.VERTICAL);
        newGalleryBtn.setGravity(android.view.Gravity.CENTER);
        newGalleryBtn.setBackgroundResource(R.drawable.photo_button_bg);
        newGalleryBtn.setClickable(true);
        newGalleryBtn.setFocusable(true);
        LinearLayout.LayoutParams galleryParams = new LinearLayout.LayoutParams(72, 72);
        newGalleryBtn.setLayoutParams(galleryParams);
        newGalleryBtn.setPadding(8, 8, 8, 8);

        ImageView galleryIcon = new ImageView(this);
        galleryIcon.setImageResource(R.drawable.ic_upload);
        galleryIcon.setLayoutParams(new LinearLayout.LayoutParams(20, 20));
        newGalleryBtn.addView(galleryIcon);

        TextView galleryText = new TextView(this);
        galleryText.setText("Gallery");
        galleryText.setTextSize(9);
        galleryText.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        newGalleryBtn.addView(galleryText);

        newGalleryBtn.setOnClickListener(v -> {
            if (checkStoragePermission()) {
                openGallery();
            }
        });
        llPhotoContainer.addView(newGalleryBtn);
    }

    // ============================================================
    // RATING METHODS
    // ============================================================

    private void setRating(int rating) {
        selectedRating = rating;
        updateStars(rating);

        if (rating > 0) {
            String[] labels = {"", "Poor 😞", "Fair 😐", "Good 🙂", "Very Good 😄", "Excellent! 🤩"};
            tvRatingLabel.setText(labels[rating]);
            tvRatingLabel.setVisibility(View.VISIBLE);
            checkSubmitEnabled();
        } else {
            tvRatingLabel.setVisibility(View.GONE);
            btnSubmit.setEnabled(false);
            btnSubmit.setAlpha(0.6f);
        }
    }

    private void updateStars(int rating) {
        for (int i = 0; i < 5; i++) {
            if (i < rating) {
                stars[i].setImageResource(R.drawable.ic_star_filled);
            } else {
                stars[i].setImageResource(R.drawable.ic_star_empty);
            }
        }
    }

    // ============================================================
    // TAGS METHODS
    // ============================================================

    private void setupTags() {
        llTagsContainer.removeAllViews();

        for (String tagText : TAG_OPTIONS) {
            TextView tag = new TextView(this);
            tag.setText(tagText);
            tag.setPadding(12, 6, 12, 6);
            tag.setTextSize(11);
            tag.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tag.setBackgroundResource(R.drawable.tag_unselected);
            tag.setTag(tagText);

            com.google.android.flexbox.FlexboxLayout.LayoutParams params =
                    new com.google.android.flexbox.FlexboxLayout.LayoutParams(
                            com.google.android.flexbox.FlexboxLayout.LayoutParams.WRAP_CONTENT,
                            com.google.android.flexbox.FlexboxLayout.LayoutParams.WRAP_CONTENT
                    );
            params.setMargins(0, 0, 8, 8);
            tag.setLayoutParams(params);

            tag.setOnClickListener(v -> toggleTag(tag, tagText));
            llTagsContainer.addView(tag);
        }
    }

    private void toggleTag(TextView tag, String tagText) {
        if (selectedTags.contains(tagText)) {
            selectedTags.remove(tagText);
            tag.setBackgroundResource(R.drawable.tag_unselected);
            tag.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        } else {
            selectedTags.add(tagText);
            tag.setBackgroundResource(R.drawable.tag_selected);
            tag.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        }
        checkSubmitEnabled();
    }

    private void checkSubmitEnabled() {
        boolean canSubmit = selectedRating > 0 && !etComment.getText().toString().trim().isEmpty();
        btnSubmit.setEnabled(canSubmit);
        btnSubmit.setAlpha(canSubmit ? 1.0f : 0.6f);
    }

    // ============================================================
    // SUBMIT REVIEW
    // ============================================================

    private void submitReview() {
        if (selectedRating == 0) {
            Toast.makeText(this, "Please select a rating", Toast.LENGTH_SHORT).show();
            return;
        }

        if (etComment.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Please write a comment", Toast.LENGTH_SHORT).show();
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

        Map<String, Object> reviewData = new HashMap<>();
        reviewData.put("stallId", currentStall.getId());
        reviewData.put("stallName", currentStall.getName());  // ✅ ADD stallName
        reviewData.put("userId", userId);
        reviewData.put("userName", userName);
        reviewData.put("rating", selectedRating);
        reviewData.put("comment", etComment.getText().toString().trim());
        reviewData.put("timestamp", Timestamp.now());

        if (hasPhoto && photoUri != null) {
            uploadPhotoAndSaveReview(reviewData);
        } else {
            saveReviewToFirestore(reviewData);
        }
    }

    private void uploadPhotoAndSaveReview(Map<String, Object> reviewData) {
        String fileName = "reviews/" + currentStall.getId() + "/" + System.currentTimeMillis() + ".jpg";
        StorageReference photoRef = storage.getReference().child(fileName);

        btnSubmit.setText("Uploading photo...");

        photoRef.putFile(photoUri)
                .addOnSuccessListener(taskSnapshot -> {
                    photoRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        reviewData.put("photoUrl", uri.toString());
                        saveReviewToFirestore(reviewData);
                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to get download URL: " + e.getMessage());
                        saveReviewToFirestore(reviewData);
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Photo upload failed: " + e.getMessage());
                    Toast.makeText(this, "Photo upload failed, review saved without photo", Toast.LENGTH_SHORT).show();
                    saveReviewToFirestore(reviewData);
                });
    }

    // ============================================================
    // SAVE REVIEW TO FIRESTORE
    // ============================================================

    private void saveReviewToFirestore(Map<String, Object> reviewData) {
        // ✅ Ensure stallName is always saved
        if (!reviewData.containsKey("stallName") || reviewData.get("stallName") == null) {
            reviewData.put("stallName", currentStall.getName());
        }
        if (!reviewData.containsKey("userName") || reviewData.get("userName") == null) {
            reviewData.put("userName", "User");
        }

        firestore.collection("reviews")
                .add(reviewData)
                .addOnSuccessListener(documentReference -> {
                    documentReference.update("reviewId", documentReference.getId());
                    Log.d(TAG, "✅ Review saved with ID: " + documentReference.getId());
                    updateStallRating(currentStall.getId());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save review: " + e.getMessage());
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Review");
                    Toast.makeText(this, "Failed to save review: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================================
    // UPDATE STALL RATING - WITH OPTIMISTIC UPDATE
    // ============================================================

    private void updateStallRating(String stallId) {
        firestore.collection("reviews")
                .whereEqualTo("stallId", stallId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    final double[] totalRating = {0};
                    final int[] reviewCount = {0};

                    for (com.google.firebase.firestore.QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Double rating = document.getDouble("rating");
                        if (rating != null) {
                            totalRating[0] += rating;
                            reviewCount[0]++;
                        }
                    }

                    final double averageRating = reviewCount[0] > 0 ? totalRating[0] / reviewCount[0] : 0;
                    final int finalReviewCount = reviewCount[0];

                    // ✅ OPTIMISTIC UPDATE - Update UI immediately
                    updateLocalStallData(averageRating, finalReviewCount);

                    Map<String, Object> updates = new HashMap<>();
                    updates.put("rating", averageRating);
                    updates.put("reviewCount", finalReviewCount);

                    firestore.collection("food_stalls")
                            .document(stallId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "✅ Stall rating updated: " + averageRating + " (" + finalReviewCount + " reviews)");
                                refreshDataManager();
                                showSuccess();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to update stall rating: " + e.getMessage());
                                showSuccess();
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to get reviews: " + e.getMessage());
                    showSuccess();
                });
    }

    // ✅ OPTIMISTIC UPDATE - Update local data immediately
    private void updateLocalStallData(double newRating, int newReviewCount) {
        if (currentStall != null) {
            currentStall.setRating(newRating);
            currentStall.setReviewCount(newReviewCount);
            Log.d(TAG, "✅ Local stall data updated: rating=" + newRating + ", reviews=" + newReviewCount);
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
                btnSubmit.setText("Submit Review");
                Toast.makeText(ReviewActivity.this, "✅ Review submitted successfully!", Toast.LENGTH_LONG).show();
                finish();
            }
        }, 2000);
    }
}