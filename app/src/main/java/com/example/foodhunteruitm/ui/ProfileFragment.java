package com.example.foodhunteruitm.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.foodhunteruitm.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private static final String TAG = "ProfileFragment";
    private static final int REQUEST_IMAGE_CAPTURE = 1001;
    private static final int REQUEST_IMAGE_PICK = 1002;
    private static final int REQUEST_PERMISSION_CAMERA = 2001;
    private static final int REQUEST_PERMISSION_STORAGE = 2002;

    // ===== VIEWS =====
    private TextView tvDisplayName, tvEmail, tvStudentId;
    private TextView tvReviewCount, tvReportCount, tvLocationCount;
    private TextView tvMyReviewCount, tvMyReportCount, tvMyLocationCount;
    private TextView tvEditAction, tvAvatarInitials;
    private ImageView ivProfileImage;
    private LinearLayout llEditProfile, llCameraIcon;
    private LinearLayout llMyReviews, llMyReports, llMyLocations;
    private LinearLayout llNotificationSettings, llLogout;
    private RelativeLayout avatarContainer;
    private LinearLayout avatarBackground;

    // ===== EDIT MODE =====
    private EditText etDisplayName;
    private boolean isEditing = false;
    private String originalDisplayName;

    // ===== FIREBASE =====
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private FirebaseStorage storage;
    private String currentUserId;
    private Uri photoUri;
    private String currentPhotoPath;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        initViews(view);
        setupListeners();

        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            currentUserId = user.getUid();
            Log.d(TAG, "Current user ID: " + currentUserId);
            loadUserData(user);
            loadStats();
        } else {
            Toast.makeText(getActivity(), "Please login", Toast.LENGTH_SHORT).show();
        }

        return view;
    }

    private void initViews(View view) {
        tvDisplayName = view.findViewById(R.id.tvDisplayName);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvStudentId = view.findViewById(R.id.tvStudentId);
        tvReviewCount = view.findViewById(R.id.tvReviewCount);
        tvReportCount = view.findViewById(R.id.tvReportCount);
        tvLocationCount = view.findViewById(R.id.tvLocationCount);
        tvMyReviewCount = view.findViewById(R.id.tvMyReviewCount);
        tvMyReportCount = view.findViewById(R.id.tvMyReportCount);
        tvMyLocationCount = view.findViewById(R.id.tvMyLocationCount);
        tvEditAction = view.findViewById(R.id.tvEditAction);
        tvAvatarInitials = view.findViewById(R.id.tvAvatarInitials);
        ivProfileImage = view.findViewById(R.id.ivProfileImage);
        avatarContainer = view.findViewById(R.id.avatarContainer);
        avatarBackground = view.findViewById(R.id.avatarBackground);

        llEditProfile = view.findViewById(R.id.llEditProfile);
        llCameraIcon = view.findViewById(R.id.llCameraIcon);
        llMyReviews = view.findViewById(R.id.llMyReviews);
        llMyReports = view.findViewById(R.id.llMyReports);
        llMyLocations = view.findViewById(R.id.llMyLocations);
        llNotificationSettings = view.findViewById(R.id.llNotificationSettings);
        llLogout = view.findViewById(R.id.llLogout);

        // Camera icon hidden by default (only shows in edit mode)
        llCameraIcon.setVisibility(View.GONE);
        ivProfileImage.setVisibility(View.GONE);
    }

    private void setupListeners() {
        // ============================================================
        // ✅ EDIT PROFILE - Toggle edit mode
        // ============================================================
        llEditProfile.setOnClickListener(v -> toggleEditMode());

        // ============================================================
        // ✅ CAMERA ICON - Change profile picture
        // ============================================================
        llCameraIcon.setOnClickListener(v -> showPhotoOptions());

        // ============================================================
        // ✅ MY REVIEWS - Navigate to MyReviewsActivity
        // ============================================================
        llMyReviews.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), MyReviewsActivity.class);
            startActivity(intent);
        });

        // ============================================================
        // ✅ MY CROWD REPORTS - Navigate to MyReportsActivity
        // ============================================================
        llMyReports.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), MyReportsActivity.class);
            startActivity(intent);
        });

        // ============================================================
        // ✅ LOCATIONS I ADDED - Navigate to MyLocationsActivity
        // ============================================================
        llMyLocations.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), MyLocationsActivity.class);
            startActivity(intent);
        });

        // ============================================================
        // ✅ NOTIFICATION SETTINGS - Navigate to NotificationSettingsActivity
        // ============================================================
        llNotificationSettings.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), NotificationSettingsActivity.class);
            startActivity(intent);
        });

        // ============================================================
        // ✅ LOGOUT
        // ============================================================
        llLogout.setOnClickListener(v -> logoutUser());
    }

    // ============================================================
    // ✅ TOGGLE EDIT MODE
    // ============================================================

    private void toggleEditMode() {
        isEditing = !isEditing;

        if (isEditing) {
            // Enter edit mode
            tvEditAction.setText("Done");
            llCameraIcon.setVisibility(View.VISIBLE);

            // Convert display name TextView to EditText
            originalDisplayName = tvDisplayName.getText().toString();
            etDisplayName = new EditText(getContext());
            etDisplayName.setText(originalDisplayName);
            etDisplayName.setTextSize(17);
            etDisplayName.setTextColor(getResources().getColor(android.R.color.white));
            etDisplayName.setBackgroundResource(R.drawable.register_input_bg);
            etDisplayName.setPadding(16, 8, 16, 8);
            etDisplayName.setHint("Enter your name");
            etDisplayName.setHintTextColor(getResources().getColor(android.R.color.white));

            // Replace TextView with EditText
            ViewGroup parent = (ViewGroup) tvDisplayName.getParent();
            int index = parent.indexOfChild(tvDisplayName);
            parent.removeView(tvDisplayName);
            parent.addView(etDisplayName, index);

            Toast.makeText(getContext(), "Edit your name and tap Done", Toast.LENGTH_SHORT).show();

        } else {
            // Exit edit mode - Save changes
            if (etDisplayName == null) {
                tvEditAction.setText("Edit");
                llCameraIcon.setVisibility(View.GONE);
                isEditing = false;
                return;
            }

            String newName = etDisplayName.getText().toString().trim();

            if (newName.isEmpty()) {
                Toast.makeText(getContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show();
                isEditing = true;
                tvEditAction.setText("Done");
                return;
            }

            // Save the new name
            saveDisplayName(newName);

            // Convert back to TextView
            tvDisplayName.setText(newName);
            ViewGroup parent = (ViewGroup) etDisplayName.getParent();
            int index = parent.indexOfChild(etDisplayName);
            parent.removeView(etDisplayName);
            parent.addView(tvDisplayName, index);

            // Update avatar initials
            updateAvatarInitials(newName);

            tvEditAction.setText("Edit");
            llCameraIcon.setVisibility(View.GONE);
            etDisplayName = null;

            Toast.makeText(getContext(), "✅ Profile updated!", Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // ✅ SAVE DISPLAY NAME
    // ============================================================

    private void saveDisplayName(String displayName) {
        if (currentUserId == null) return;

        // 1. Update Firestore
        Map<String, Object> updates = new HashMap<>();
        updates.put("displayName", displayName);

        firestore.collection("users")
                .document(currentUserId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Display name updated in Firestore");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update Firestore: " + e.getMessage());
                });

        // 2. Update Firebase Auth
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                    .setDisplayName(displayName)
                    .build();
            user.updateProfile(profileUpdates)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "✅ Display name updated in Auth");
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to update Auth: " + e.getMessage());
                    });
        }
    }

    // ============================================================
    // ✅ UPDATE AVATAR INITIALS
    // ============================================================

    private void updateAvatarInitials(String name) {
        if (name == null || name.isEmpty()) {
            tvAvatarInitials.setText("U");
            return;
        }
        String[] parts = name.split(" ");
        String initials = "";
        if (parts.length >= 2) {
            initials = parts[0].substring(0, 1) + parts[1].substring(0, 1);
        } else {
            initials = name.substring(0, Math.min(2, name.length()));
        }
        tvAvatarInitials.setText(initials.toUpperCase());
    }

    // ============================================================
    // ✅ PROFILE PICTURE - Photo Options
    // ============================================================

    private void showPhotoOptions() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        builder.setTitle("Change Profile Picture");
        builder.setItems(new String[]{"📸 Take Photo", "🖼️ Choose from Gallery"}, (dialog, which) -> {
            if (which == 0) {
                if (checkCameraPermission()) {
                    dispatchTakePictureIntent();
                }
            } else {
                if (checkStoragePermission()) {
                    dispatchPickPictureIntent();
                }
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private boolean checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_PERMISSION_CAMERA);
            return false;
        }
        return true;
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

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_PERMISSION_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                dispatchTakePictureIntent();
            } else {
                Toast.makeText(getContext(), "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQUEST_PERMISSION_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                dispatchPickPictureIntent();
            } else {
                Toast.makeText(getContext(), "Storage permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
            try {
                File photoFile = createImageFile();
                if (photoFile != null) {
                    Uri photoURI = FileProvider.getUriForFile(requireContext(),
                            requireContext().getPackageName() + ".fileprovider",
                            photoFile);
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                    startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
                }
            } catch (IOException ex) {
                Toast.makeText(getContext(), "Error creating image file", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = requireContext().getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void dispatchPickPictureIntent() {
        Intent pickIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickIntent.setType("image/*");
        startActivityForResult(pickIntent, REQUEST_IMAGE_PICK);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == getActivity().RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_CAPTURE) {
                if (currentPhotoPath != null) {
                    photoUri = Uri.fromFile(new File(currentPhotoPath));
                    uploadProfilePicture(photoUri);
                }
            } else if (requestCode == REQUEST_IMAGE_PICK) {
                if (data != null && data.getData() != null) {
                    photoUri = data.getData();
                    uploadProfilePicture(photoUri);
                }
            }
        }
    }

    // ============================================================
    // ✅ UPLOAD PROFILE PICTURE - FIXED
    // ============================================================

    private void uploadProfilePicture(Uri imageUri) {
        if (currentUserId == null) {
            Toast.makeText(getContext(), "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        if (getContext() == null) return;

        Toast.makeText(getContext(), "Uploading profile picture...", Toast.LENGTH_SHORT).show();

        // ✅ Use a unique filename with timestamp to avoid conflicts
        String fileName = "profile_pictures/" + currentUserId + "_" + System.currentTimeMillis() + ".jpg";
        StorageReference photoRef = storage.getReference().child(fileName);

        Log.d(TAG, "Uploading to: " + fileName);

        photoRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    Log.d(TAG, "✅ Upload successful, getting download URL...");

                    // Get download URL
                    photoRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        Log.d(TAG, "✅ Download URL: " + imageUrl);

                        // Save URL to Firestore
                        saveProfileImageUrl(imageUrl);

                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to get download URL: " + e.getMessage());
                        Toast.makeText(getContext(), "Failed to get image URL: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to upload: " + e.getMessage());
                    Toast.makeText(getContext(), "Failed to upload: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void saveProfileImageUrl(String imageUrl) {
        if (currentUserId == null || getContext() == null) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("profileImageUrl", imageUrl);

        firestore.collection("users")
                .document(currentUserId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Profile picture URL saved to Firestore");
                    loadProfileImage(imageUrl);
                    Toast.makeText(getContext(), "✅ Profile picture updated!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save URL: " + e.getMessage());
                    Toast.makeText(getContext(), "Image uploaded but failed to save URL", Toast.LENGTH_SHORT).show();
                    // Still show the image since it was uploaded
                    loadProfileImage(imageUrl);
                });
    }

    // ============================================================
    // ✅ LOAD PROFILE IMAGE
    // ============================================================

    private void loadProfileImage(String imageUrl) {
        if (getContext() == null) return;

        // Hide initials, show image
        avatarBackground.setVisibility(View.GONE);
        ivProfileImage.setVisibility(View.VISIBLE);

        Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.ic_profile_placeholder)
                .error(R.drawable.ic_profile_placeholder)
                .circleCrop()
                .into(ivProfileImage);
    }

    // ============================================================
    // ✅ LOAD USER DATA
    // ============================================================

    private void loadUserData(FirebaseUser user) {
        String displayName = user.getDisplayName();
        String email = user.getEmail();

        tvDisplayName.setText(displayName != null ? displayName : "User");
        tvEmail.setText(email != null ? email : "No email");
        tvStudentId.setText("Loading...");

        // Update avatar initials
        updateAvatarInitials(displayName != null ? displayName : "User");

        // Load student ID and profile image from Firestore
        firestore.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String studentId = documentSnapshot.getString("studentId");
                        String name = documentSnapshot.getString("displayName");
                        String profileImageUrl = documentSnapshot.getString("profileImageUrl");

                        if (studentId != null && !studentId.isEmpty()) {
                            tvStudentId.setText(studentId);
                        } else {
                            tvStudentId.setText("Not set");
                        }

                        if (name != null && !name.isEmpty()) {
                            tvDisplayName.setText(name);
                            updateAvatarInitials(name);
                        }

                        // Load profile image if exists
                        if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                            loadProfileImage(profileImageUrl);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load user data: " + e.getMessage());
                    tvStudentId.setText("Error loading");
                });
    }

    // ============================================================
    // ✅ LOAD STATS FROM FIRESTORE
    // ============================================================

    private void loadStats() {
        if (currentUserId == null || currentUserId.isEmpty()) {
            Log.e(TAG, "User ID is null or empty");
            return;
        }

        Log.d(TAG, "========================================");
        Log.d(TAG, "Loading stats for user: " + currentUserId);
        Log.d(TAG, "========================================");

        // 1. LOAD REVIEW COUNT
        firestore.collection("reviews")
                .whereEqualTo("userId", currentUserId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    String countStr = String.valueOf(count);
                    tvReviewCount.setText(countStr);
                    tvMyReviewCount.setText(countStr);
                    Log.d(TAG, "✅ Reviews count: " + count);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load reviews count: " + e.getMessage());
                    tvReviewCount.setText("0");
                    tvMyReviewCount.setText("0");
                });

        // 2. LOAD CROWD REPORTS COUNT
        firestore.collection("crowd_reports")
                .whereEqualTo("userId", currentUserId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    String countStr = String.valueOf(count);
                    tvReportCount.setText(countStr);
                    tvMyReportCount.setText(countStr);
                    Log.d(TAG, "✅ Crowd reports count: " + count);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load crowd reports count: " + e.getMessage());
                    tvReportCount.setText("0");
                    tvMyReportCount.setText("0");
                });

        // 3. LOAD LOCATIONS ADDED COUNT
        firestore.collection("food_stalls")
                .whereEqualTo("addedBy", currentUserId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    String countStr = String.valueOf(count);
                    tvLocationCount.setText(countStr);
                    tvMyLocationCount.setText(countStr);
                    Log.d(TAG, "✅ Locations added count: " + count);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load locations count: " + e.getMessage());
                    tvLocationCount.setText("0");
                    tvMyLocationCount.setText("0");
                });
    }

    // ============================================================
    // ✅ REFRESH STATS (Call this when returning to profile)
    // ============================================================

    @Override
    public void onResume() {
        super.onResume();
        if (currentUserId != null && !currentUserId.isEmpty()) {
            loadStats();
        }
    }

    // ============================================================
    // ✅ LOGOUT
    // ============================================================

    private void logoutUser() {
        auth.signOut();
        Toast.makeText(getActivity(), "Logged out", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(getActivity(), LoginActivity.class));
        getActivity().finish();
    }
}