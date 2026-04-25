package com.stratex.queuecare.auth;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;

import com.canhub.cropper.CropImageContract;
import com.canhub.cropper.CropImageContractOptions;
import com.canhub.cropper.CropImageOptions;
import com.canhub.cropper.CropImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.stratex.queuecare.DashboardActivity;
import com.stratex.queuecare.R;
import com.stratex.queuecare.models.User;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class CompleteProfileActivity extends AppCompatActivity {

    private ImageView profileImage;
    private Spinner genderSpinner;
    private EditText birthdayInput, phoneInput, philhealthInput;
    private Button continueBtn;
    private Uri imageUri;
    
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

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
        setContentView(R.layout.activity_complete_profile);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        profileImage = findViewById(R.id.profileImage);
        genderSpinner = findViewById(R.id.genderSpinner);
        birthdayInput = findViewById(R.id.birthdayInput);
        phoneInput = findViewById(R.id.phoneInput);
        philhealthInput = findViewById(R.id.philhealthInput);
        continueBtn = findViewById(R.id.continueBtn);

        setupGenderSpinner();
        
        birthdayInput.setOnClickListener(v -> showDatePicker());
        
        findViewById(R.id.editImageBtn).setOnClickListener(v -> {
            startImagePicker();
        });

        continueBtn.setOnClickListener(v -> saveProfileInfo());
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

    private void setupGenderSpinner() {
        String[] genders = {"Select Gender", "Male", "Female", "Other"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, genders);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        genderSpinner.setAdapter(adapter);
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, year1, month1, dayOfMonth) -> {
            String date = dayOfMonth + "/" + (month1 + 1) + "/" + year1;
            birthdayInput.setText(date);
        }, year, month, day);
        datePickerDialog.show();
    }

    private void saveProfileInfo() {
        String gender = genderSpinner.getSelectedItem().toString();
        String birthday = birthdayInput.getText().toString().trim();
        String phone = phoneInput.getText().toString().trim();
        String philhealth = philhealthInput.getText().toString().trim();

        if (gender.equals("Select Gender")) {
            Toast.makeText(this, "Please select your gender", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(birthday)) {
            birthdayInput.setError("Birthday is required");
            return;
        }

        if (TextUtils.isEmpty(phone)) {
            phoneInput.setError("Phone number is required");
            return;
        }

        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser != null) {
            String uid = firebaseUser.getUid();
            
            continueBtn.setEnabled(false);
            continueBtn.setText("Saving...");

            Map<String, Object> updates = new HashMap<>();
            updates.put("gender", gender);
            updates.put("birthday", birthday);
            updates.put("phoneNumber", phone);
            if (!TextUtils.isEmpty(philhealth)) {
                updates.put("philhealthId", philhealth);
            }

            if (imageUri != null) {
                String base64Image = encodeImageToBase64(imageUri);
                if (base64Image != null) {
                    updates.put("profilePictureUrl", base64Image);
                }
            }

            mDatabase.child("users").child(uid).updateChildren(updates)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            mDatabase.child("users").child(uid).child("role").get().addOnCompleteListener(roleTask -> {
                                if (roleTask.isSuccessful() && roleTask.getResult().getValue() == null) {
                                    mDatabase.child("users").child(uid).child("role").setValue(User.ROLE_USER);
                                }
                                startActivity(new Intent(CompleteProfileActivity.this, DashboardActivity.class));
                                finishAffinity();
                            });
                        } else {
                            continueBtn.setEnabled(true);
                            continueBtn.setText("Save and Continue");
                            Toast.makeText(CompleteProfileActivity.this, "Failed to save profile", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private String encodeImageToBase64(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream);
            byte[] byteArray = outputStream.toByteArray();
            return Base64.encodeToString(byteArray, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }
}
