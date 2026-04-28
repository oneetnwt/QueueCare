package com.stratex.queuecare;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.canhub.cropper.CropImageContract;
import com.canhub.cropper.CropImageContractOptions;
import com.canhub.cropper.CropImageOptions;
import com.canhub.cropper.CropImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.models.User;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private EditText firstNameInput, lastNameInput, phoneInput, philhealthInput;
    private Spinner genderSpinner;
    private TextView saveBtn, changePhotoBtn;
    private ImageView backBtn, profileImage;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private Uri imageUri;

    private final ActivityResultLauncher<CropImageContractOptions> cropImageLauncher = registerForActivityResult(
            new CropImageContract(),
            result -> {
                if (result.isSuccessful()) {
                    imageUri = result.getUriContent();
                    profileImage.setImageURI(imageUri);
                } else {
                    Exception error = result.getError();
                    if (error != null) {
                        Toast.makeText(this, "Cropping failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        firstNameInput = findViewById(R.id.firstNameInput);
        lastNameInput = findViewById(R.id.lastNameInput);
        genderSpinner = findViewById(R.id.genderSpinner);
        phoneInput = findViewById(R.id.phoneInput);
        philhealthInput = findViewById(R.id.philhealthInput);
        saveBtn = findViewById(R.id.saveBtn);
        backBtn = findViewById(R.id.backBtn);
        profileImage = findViewById(R.id.profileImage);
        changePhotoBtn = findViewById(R.id.changePhotoBtn);

        setupGenderSpinner();

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            loadUserData(user.getUid());
        }

        backBtn.setOnClickListener(v -> finish());
        saveBtn.setOnClickListener(v -> saveChanges());
        changePhotoBtn.setOnClickListener(v -> startImagePicker());
    }

    private void setupGenderSpinner() {
        String[] genders = {"Select Gender", "Male", "Female", "Other"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, genders);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        genderSpinner.setAdapter(adapter);
    }

    private void startImagePicker() {
        CropImageOptions cropImageOptions = new CropImageOptions();
        cropImageOptions.guidelines = CropImageView.Guidelines.ON;
        cropImageOptions.fixAspectRatio = true;
        cropImageOptions.aspectRatioX = 1;
        cropImageOptions.aspectRatioY = 1;
        cropImageOptions.cropShape = CropImageView.CropShape.OVAL;
        cropImageOptions.showProgressBar = true;

        CropImageContractOptions options = new CropImageContractOptions(null, cropImageOptions);
        cropImageLauncher.launch(options);
    }

    private void loadUserData(String uid) {
        mDatabase.child("users").child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    firstNameInput.setText(user.getFirstName());
                    lastNameInput.setText(user.getLastName());
                    phoneInput.setText(user.getPhoneNumber());
                    philhealthInput.setText(user.getPhilhealthId());

                    if (user.getGender() != null) {
                        setSpinnerValue(genderSpinner, user.getGender());
                    }
                    
                    if (user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isEmpty()) {
                        try {
                            byte[] imageBytes = Base64.decode(user.getProfilePictureUrl(), Base64.NO_WRAP);
                            Glide.with(EditProfileActivity.this)
                                    .asBitmap()
                                    .load(imageBytes)
                                    .placeholder(R.drawable.ic_profile)
                                    .into(profileImage);
                        } catch (Exception e) {
                            profileImage.setImageResource(R.drawable.ic_profile);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void setSpinnerValue(Spinner spinner, String value) {
        ArrayAdapter adapter = (ArrayAdapter) spinner.getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                break;
            }
        }
    }

    private void saveChanges() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        String firstName = firstNameInput.getText().toString().trim();
        String lastName = lastNameInput.getText().toString().trim();
        String gender = genderSpinner.getSelectedItem().toString();
        String phone = phoneInput.getText().toString().trim();
        String philhealth = philhealthInput.getText().toString().trim();

        if (TextUtils.isEmpty(firstName) || TextUtils.isEmpty(lastName) || TextUtils.isEmpty(phone)) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (gender.equals("Select Gender")) {
            Toast.makeText(this, "Please select your gender", Toast.LENGTH_SHORT).show();
            return;
        }

        String phoneRegex = "^(09|\\+639)\\d{9}$";
        if (!phone.matches(phoneRegex)) {
            phoneInput.setError("Please enter a valid Philippine mobile number");
            return;
        }

        saveBtn.setEnabled(false);
        saveBtn.setText("Saving...");

        if (imageUri != null) {
            String base64Image = encodeImageToBase64(imageUri);
            saveDataToDatabase(user.getUid(), firstName, lastName, gender, phone, philhealth, base64Image);
        } else {
            saveDataToDatabase(user.getUid(), firstName, lastName, gender, phone, philhealth, null);
        }
    }

    private String encodeImageToBase64(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream); // Increased quality
            byte[] byteArray = outputStream.toByteArray();
            return Base64.encodeToString(byteArray, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private void saveDataToDatabase(String uid, String firstName, String lastName, String gender, String phone, String philhealth, String base64Image) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("firstName", firstName);
        updates.put("lastName", lastName);
        updates.put("gender", gender);
        updates.put("phoneNumber", phone);
        updates.put("philhealthId", philhealth);
        if (base64Image != null) {
            updates.put("profilePictureUrl", base64Image);
        }

        mDatabase.child("users").child(uid).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    saveBtn.setEnabled(true);
                    saveBtn.setText("Save");
                    Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
