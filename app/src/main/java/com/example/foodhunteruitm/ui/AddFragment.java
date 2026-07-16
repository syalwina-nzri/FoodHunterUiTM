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
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;
import com.example.foodhunteruitm.utils.DataManager;
import com.example.foodhunteruitm.utils.LocationManager;
import com.google.android.flexbox.FlexboxLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AddFragment extends Fragment {

    private static final String TAG = "AddFragment";
    private static final int REQUEST_CAMERA = 1001;
    private static final int REQUEST_GALLERY = 1002;
    private static final int REQUEST_PICK_LOCATION = 1003;
    private static final int REQUEST_PERMISSION_CAMERA = 2001;
    private static final int REQUEST_PERMISSION_STORAGE = 2002;
    private static final int MAX_PHOTOS = 5;

    // ===== VIEWS =====
    private EditText etStallName, etLocation, etPriceRange, etOpeningHours, etDescription;
    private TextView tvPhotoCount, tvNoPhotos;
    private LinearLayout llPhotoContainer, llCameraButton, llGalleryButton;
    private Button btnSubmit, btnPickLocation;
    private TextView tvLocationStatus;
    private FrameLayout flSuccessOverlay;
    private FlexboxLayout llTagsContainer;

    // ===== DATA =====
    private List<Uri> photoUris;
    private int photoCount = 0;
    private double selectedLatitude = 0;
    private double selectedLongitude = 0;
    private boolean locationSelected = false;
    private List<String> selectedTags;

    // For camera capture
    private Uri capturedImageUri;
    private String currentPhotoPath;

    // Available tags
    private final List<String> AVAILABLE_TAGS = Arrays.asList(
            "Food", "Campus", "Halal", "Affordable",
            "Popular", "Must Try", "Budget", "Premium",
            "Cafe", "Local Food", "Fast Food", "Takeaway"
    );

    // ===== FIREBASE =====
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private FirebaseStorage storage;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add, container, false);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        photoUris = new ArrayList<>();
        selectedTags = new ArrayList<>();

        // Default tags
        selectedTags.add("Food");
        selectedTags.add("Campus");

        initViews(view);
        setupListeners();
        setupTagSelection();
        updatePhotoCount();

        return view;
    }

    private void initViews(View view) {
        etStallName = view.findViewById(R.id.etStallName);
        etLocation = view.findViewById(R.id.etLocation);
        etPriceRange = view.findViewById(R.id.etPriceRange);
        etOpeningHours = view.findViewById(R.id.etOpeningHours);
        etDescription = view.findViewById(R.id.etDescription);

        tvPhotoCount = view.findViewById(R.id.tvPhotoCount);
        tvNoPhotos = view.findViewById(R.id.tvNoPhotos);

        llPhotoContainer = view.findViewById(R.id.llPhotoContainer);
        llCameraButton = view.findViewById(R.id.llCameraButton);
        llGalleryButton = view.findViewById(R.id.llGalleryButton);

        btnSubmit = view.findViewById(R.id.btnSubmit);
        btnPickLocation = view.findViewById(R.id.btnPickLocation);
        tvLocationStatus = view.findViewById(R.id.tvLocationStatus);

        flSuccessOverlay = view.findViewById(R.id.flSuccessOverlay);
        llTagsContainer = view.findViewById(R.id.llTagsContainer);
    }

    private void setupListeners() {
        llCameraButton.setOnClickListener(v -> {
            if (checkCameraPermission()) {
                openCamera();
            }
        });

        llGalleryButton.setOnClickListener(v -> {
            if (checkStoragePermission()) {
                openGallery();
            }
        });

        btnPickLocation.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), MapPickerActivity.class);
            startActivityForResult(intent, REQUEST_PICK_LOCATION);
        });

        btnSubmit.setOnClickListener(v -> submitLocation());
    }

    // ============================================================
    // TAG SELECTION
    // ============================================================

    private void setupTagSelection() {
        llTagsContainer.removeAllViews();

        for (String tagText : AVAILABLE_TAGS) {
            TextView tagView = createTagChip(tagText);
            llTagsContainer.addView(tagView);
        }
    }

    private TextView createTagChip(String tagText) {
        TextView tag = new TextView(getContext());
        tag.setText(tagText);
        tag.setPadding(16, 10, 16, 10);
        tag.setTextSize(12);
        tag.setTag(tagText);

        FlexboxLayout.LayoutParams params = new FlexboxLayout.LayoutParams(
                FlexboxLayout.LayoutParams.WRAP_CONTENT,
                FlexboxLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 10, 10);
        tag.setLayoutParams(params);

        if (selectedTags.contains(tagText)) {
            tag.setBackgroundResource(R.drawable.tag_selected);
            tag.setTextColor(ContextCompat.getColor(getContext(), android.R.color.white));
        } else {
            tag.setBackgroundResource(R.drawable.tag_unselected);
            tag.setTextColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
        }

        tag.setOnClickListener(v -> toggleTagSelection(tag, tagText));

        return tag;
    }

    private void toggleTagSelection(TextView tag, String tagText) {
        // Prevent deselecting required tags
        if (selectedTags.contains(tagText) && (tagText.equals("Food") || tagText.equals("Campus"))) {
            Toast.makeText(getContext(), "Food and Campus tags are required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedTags.contains(tagText)) {
            selectedTags.remove(tagText);
            tag.setBackgroundResource(R.drawable.tag_unselected);
            tag.setTextColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
            Toast.makeText(getContext(), "Removed: " + tagText, Toast.LENGTH_SHORT).show();
        } else {
            selectedTags.add(tagText);
            tag.setBackgroundResource(R.drawable.tag_selected);
            tag.setTextColor(ContextCompat.getColor(getContext(), android.R.color.white));
            Toast.makeText(getContext(), "Added: " + tagText, Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // CAMERA & GALLERY
    // ============================================================

    private boolean checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_PERMISSION_CAMERA);
            return false;
        }
        return true;
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
            try {
                File photoFile = createImageFile();
                if (photoFile != null) {
                    Uri photoURI = FileProvider.getUriForFile(requireContext(),
                            requireContext().getPackageName() + ".fileprovider",
                            photoFile);
                    capturedImageUri = photoURI;
                    currentPhotoPath = photoFile.getAbsolutePath();
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                    startActivityForResult(takePictureIntent, REQUEST_CAMERA);
                }
            } catch (IOException ex) {
                Toast.makeText(getContext(), "Error creating image file", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(getContext(), "Camera not available", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private boolean checkStoragePermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_PERMISSION_STORAGE);
                return false;
            }
        }
        return true;
    }

    private void openGallery() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryIntent.setType("image/*");
        startActivityForResult(galleryIntent, REQUEST_GALLERY);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_PERMISSION_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(getContext(), "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQUEST_PERMISSION_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                Toast.makeText(getContext(), "Storage permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == getActivity().RESULT_OK) {
            if (requestCode == REQUEST_CAMERA) {
                if (capturedImageUri != null) {
                    addPhotoFromUri(capturedImageUri);
                    capturedImageUri = null;
                } else {
                    Toast.makeText(getContext(), "Failed to capture image", Toast.LENGTH_SHORT).show();
                }
            } else if (requestCode == REQUEST_GALLERY) {
                if (data != null && data.getData() != null) {
                    addPhotoFromUri(data.getData());
                }
            } else if (requestCode == REQUEST_PICK_LOCATION) {
                if (data != null) {
                    double lat = data.getDoubleExtra("latitude", 0);
                    double lng = data.getDoubleExtra("longitude", 0);
                    if (lat != 0 && lng != 0) {
                        selectedLatitude = lat;
                        selectedLongitude = lng;
                        locationSelected = true;
                        tvLocationStatus.setText("📍 Location set! (" + String.format("%.6f", lat) + ", " + String.format("%.6f", lng) + ")");
                        tvLocationStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark));
                        btnPickLocation.setText("Change Location");
                        Toast.makeText(getContext(), "Location saved!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        } else {
            Toast.makeText(getContext(), "Cancelled", Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // ADD PHOTO FROM URI
    // ============================================================

    private void addPhotoFromUri(Uri imageUri) {
        if (photoCount >= MAX_PHOTOS) {
            Toast.makeText(getContext(), "Maximum " + MAX_PHOTOS + " photos allowed", Toast.LENGTH_SHORT).show();
            return;
        }

        photoCount++;
        photoUris.add(imageUri);
        updatePhotoCount();
        tvNoPhotos.setVisibility(View.GONE);

        View photoView = getLayoutInflater().inflate(R.layout.item_photo_placeholder, llPhotoContainer, false);

        ImageView ivPhoto = photoView.findViewById(R.id.ivPhoto);
        ImageView ivRemovePhoto = photoView.findViewById(R.id.ivRemovePhoto);

        Glide.with(this)
                .load(imageUri)
                .centerCrop()
                .placeholder(R.drawable.ic_image_placeholder)
                .into(ivPhoto);

        ivRemovePhoto.setOnClickListener(v -> {
            llPhotoContainer.removeView(photoView);
            photoCount--;
            photoUris.remove(imageUri);
            updatePhotoCount();
            if (photoCount == 0) {
                tvNoPhotos.setVisibility(View.VISIBLE);
            }
            Toast.makeText(getContext(), "Photo removed", Toast.LENGTH_SHORT).show();
        });

        llPhotoContainer.addView(photoView);
        Toast.makeText(getContext(), "Photo added!", Toast.LENGTH_SHORT).show();
    }

    private void updatePhotoCount() {
        tvPhotoCount.setText(photoCount + "/" + MAX_PHOTOS);
    }

    // ============================================================
    // SUBMIT LOCATION (UPDATED VALIDATION)
    // ============================================================

    private void submitLocation() {
        String stallName = etStallName.getText().toString().trim();
        String location = etLocation.getText().toString().trim();
        String priceRange = etPriceRange.getText().toString().trim();
        String openingHours = etOpeningHours.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        // ===== MANDATORY VALIDATIONS =====

        // 1. Stall Name
        if (TextUtils.isEmpty(stallName)) {
            etStallName.setError("Stall name is required");
            etStallName.requestFocus();
            return;
        }

        // 2. Location
        if (TextUtils.isEmpty(location)) {
            etLocation.setError("Location is required");
            etLocation.requestFocus();
            return;
        }

        // 3. Location on Map
        if (!locationSelected) {
            Toast.makeText(getContext(), "Please pick the stall location on the map", Toast.LENGTH_SHORT).show();
            return;
        }

        // 4. Price Range
        if (TextUtils.isEmpty(priceRange)) {
            etPriceRange.setError("Price range is required");
            etPriceRange.requestFocus();
            return;
        }

        // 5. Operating Hours
        if (TextUtils.isEmpty(openingHours)) {
            etOpeningHours.setError("Operating hours are required");
            etOpeningHours.requestFocus();
            return;
        }

        // ===== OPTIONAL: Description, Tags, Photos are not validated =====

        // Check if user is logged in
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(getContext(), "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        String userId = user.getUid();

        Map<String, Object> locationData = new HashMap<>();
        locationData.put("stallName", stallName);
        locationData.put("location", location);
        locationData.put("priceRange", priceRange);
        locationData.put("operatingHours", openingHours);
        locationData.put("description", description);
        locationData.put("addedBy", userId);
        locationData.put("latitude", selectedLatitude);
        locationData.put("longitude", selectedLongitude);
        locationData.put("timestamp", FieldValue.serverTimestamp());
        locationData.put("crowdLevel", "low");
        locationData.put("tags", selectedTags);
        locationData.put("rating", 0);
        locationData.put("reviewCount", 0);

        // If photos exist, upload them; otherwise just save the location
        if (!photoUris.isEmpty()) {
            // Save location first, then upload photos
            firestore.collection("food_stalls")
                    .add(locationData)
                    .addOnSuccessListener(documentReference -> {
                        documentReference.update("locationId", documentReference.getId())
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Location saved! ID: " + documentReference.getId());
                                    uploadPhotos(documentReference.getId());
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Failed to update locationId: " + e.getMessage());
                                    showSuccess(); // Still show success because location was saved
                                });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to save location: " + e.getMessage());
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Submit Location");
                        Toast.makeText(getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            // No photos – just save location
            firestore.collection("food_stalls")
                    .add(locationData)
                    .addOnSuccessListener(documentReference -> {
                        documentReference.update("locationId", documentReference.getId())
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Location saved! ID: " + documentReference.getId());
                                    showSuccess();
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Failed to update locationId: " + e.getMessage());
                                    showSuccess();
                                });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to save location: " + e.getMessage());
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Submit Location");
                        Toast.makeText(getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void uploadPhotos(String locationId) {
        for (int i = 0; i < photoUris.size(); i++) {
            Uri photoUri = photoUris.get(i);
            String fileName = "food_stalls/" + locationId + "/photo_" + i + ".jpg";
            StorageReference photoRef = storage.getReference().child(fileName);

            final int currentIndex = i;
            photoRef.putFile(photoUri)
                    .addOnSuccessListener(taskSnapshot -> {
                        photoRef.getDownloadUrl().addOnSuccessListener(uri -> {
                            String imageUrl = uri.toString();
                            Log.d(TAG, "✅ Image URL: " + imageUrl);

                            if (currentIndex == 0) {
                                firestore.collection("food_stalls")
                                        .document(locationId)
                                        .update("imageUrl", imageUrl)
                                        .addOnSuccessListener(aVoid -> {
                                            Log.d(TAG, "✅ Cover image URL saved for stall: " + locationId);
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.e(TAG, "Failed to save image URL: " + e.getMessage());
                                        });
                            }

                            if (currentIndex == photoUris.size() - 1) {
                                showSuccess();
                            }
                        }).addOnFailureListener(e -> {
                            Log.e(TAG, "Failed to get download URL: " + e.getMessage());
                            if (currentIndex == photoUris.size() - 1) {
                                showSuccess();
                            }
                        });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to upload photo " + currentIndex + ": " + e.getMessage());
                        if (currentIndex == photoUris.size() - 1) {
                            showSuccess();
                        }
                    });
        }
    }

    private void showSuccess() {
        flSuccessOverlay.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        refreshDataManager();

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                flSuccessOverlay.setVisibility(View.GONE);
                btnSubmit.setEnabled(true);
                btnSubmit.setText("Submit Location");
                clearForm();
                Toast.makeText(getContext(), "Location added successfully! 🎉", Toast.LENGTH_LONG).show();
            }
        }, 2000);
    }

    private void refreshDataManager() {
        LocationManager locationManager = LocationManager.getInstance(requireContext());
        double lat = locationManager.getCurrentLatitude();
        double lng = locationManager.getCurrentLongitude();

        DataManager dataManager = DataManager.getInstance(requireContext());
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

    private void clearForm() {
        etStallName.setText("");
        etLocation.setText("");
        etPriceRange.setText("");
        etOpeningHours.setText("");
        etDescription.setText("");
        llPhotoContainer.removeAllViews();
        photoUris.clear();
        photoCount = 0;
        updatePhotoCount();
        tvNoPhotos.setVisibility(View.VISIBLE);
        locationSelected = false;
        selectedLatitude = 0;
        selectedLongitude = 0;
        tvLocationStatus.setText("No location selected");
        tvLocationStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        btnPickLocation.setText("📍 Pick Location on Map");

        selectedTags.clear();
        selectedTags.add("Food");
        selectedTags.add("Campus");
        setupTagSelection();
    }
}