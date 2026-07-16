package com.example.foodhunteruitm.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.foodhunteruitm.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private static final String TAG = "EditProfileActivity";

    // ===== VIEWS =====
    private ImageView ivBack;
    private EditText etDisplayName, etStudentId, etEmail;
    private Button btnSave;

    // ===== FIREBASE =====
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        currentUser = auth.getCurrentUser();

        initViews();
        setupListeners();
        loadUserData();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        etDisplayName = findViewById(R.id.etDisplayName);
        etStudentId = findViewById(R.id.etStudentId);
        etEmail = findViewById(R.id.etEmail);
        btnSave = findViewById(R.id.btnSave);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());

        btnSave.setOnClickListener(v -> saveProfile());
    }

    private void loadUserData() {
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Set email (read-only)
        String email = currentUser.getEmail();
        etEmail.setText(email != null ? email : "");
        etEmail.setEnabled(false); // Email is read-only

        // Load display name and student ID from Firestore
        firestore.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String displayName = documentSnapshot.getString("displayName");
                        String studentId = documentSnapshot.getString("studentId");

                        if (displayName != null) {
                            etDisplayName.setText(displayName);
                        } else if (currentUser.getDisplayName() != null) {
                            etDisplayName.setText(currentUser.getDisplayName());
                        }

                        if (studentId != null) {
                            etStudentId.setText(studentId);
                        }
                    } else {
                        // If user document doesn't exist, use auth display name
                        if (currentUser.getDisplayName() != null) {
                            etDisplayName.setText(currentUser.getDisplayName());
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load user data: " + e.getMessage());
                    Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show();
                });
    }

    private void saveProfile() {
        String displayName = etDisplayName.getText().toString().trim();
        String studentId = etStudentId.getText().toString().trim();

        if (TextUtils.isEmpty(displayName)) {
            etDisplayName.setError("Name is required");
            etDisplayName.requestFocus();
            return;
        }

        btnSave.setEnabled(false);
        btnSave.setText("Saving...");

        String userId = currentUser.getUid();

        Map<String, Object> userData = new HashMap<>();
        userData.put("displayName", displayName);
        userData.put("studentId", studentId);
        userData.put("email", currentUser.getEmail());

        firestore.collection("users")
                .document(userId)
                .set(userData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ User profile updated successfully");

                    // ✅ Update Firebase Auth display name
                    FirebaseUser user = auth.getCurrentUser();
                    if (user != null) {
                        com.google.firebase.auth.UserProfileChangeRequest profileUpdates =
                                new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                        .setDisplayName(displayName)
                                        .build();
                        user.updateProfile(profileUpdates)
                                .addOnSuccessListener(aVoid2 -> {
                                    Log.d(TAG, "✅ Auth display name updated");
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Failed to update auth display name: " + e.getMessage());
                                });
                    }

                    btnSave.setEnabled(true);
                    btnSave.setText("Save");
                    Toast.makeText(EditProfileActivity.this, "✅ Profile updated successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update profile: " + e.getMessage());
                    btnSave.setEnabled(true);
                    btnSave.setText("Save");
                    Toast.makeText(EditProfileActivity.this, "Failed to update profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}