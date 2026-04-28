package com.stratex.queuecare;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.stratex.queuecare.models.User;

public class DashboardActivity extends AppCompatActivity {

    private String userRole = User.ROLE_USER;
    private MaterialButton fabAction;
    private View loadingOverlay;
    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        loadingOverlay = findViewById(R.id.loadingOverlay);
        bottomNavigationView = findViewById(R.id.bottomNavigation);
        fabAction = findViewById(R.id.fab_book);
        
        bottomNavigationView.setVisibility(View.GONE);
        fabAction.setVisibility(View.GONE);
        
        checkUserRoleAndLoad();

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                if (User.ROLE_MEDICAL_WORKER.equals(userRole)) {
                    loadFragment(new WorkerDashboardFragment());
                } else {
                    loadFragment(new DashboardFragment());
                }
                return true;
            } else if (itemId == R.id.nav_appointments) {
                loadFragment(new AppointmentsFragment());
                return true;
            } else if (itemId == R.id.nav_messages) {
                loadFragment(new MessagesFragment());
                return true;
            }
            return false;
        });

        fabAction.setOnClickListener(v -> {
            if (User.ROLE_MEDICAL_WORKER.equals(userRole)) {
                initiateScan();
            } else {
                BookingBottomSheet bookingBottomSheet = new BookingBottomSheet();
                bookingBottomSheet.show(getSupportFragmentManager(), "BookingBottomSheet");
            }
        });
    }

    private void initiateScan() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setCaptureActivity(CustomScannerActivity.class);
        integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
        integrator.setPrompt(""); // Removed the prompt text
        integrator.setCameraId(0);
        integrator.setBeepEnabled(true);
        integrator.setBarcodeImageEnabled(true);
        integrator.initiateScan();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() == null) {
                Toast.makeText(this, "Cancelled", Toast.LENGTH_LONG).show();
            } else {
                handleScannedData(result.getContents());
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void handleScannedData(String contents) {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (currentFragment instanceof WorkerDashboardFragment) {
            ((WorkerDashboardFragment) currentFragment).handleScanResult(contents);
        } else {
            Toast.makeText(this, "Scanned: " + contents, Toast.LENGTH_LONG).show();
        }
    }

    private void checkUserRoleAndLoad() {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(firebaseUser.getUid());
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        userRole = user.getRole();
                        updateFabIcon();
                        if (User.ROLE_MEDICAL_WORKER.equals(userRole)) {
                            loadFragment(new WorkerDashboardFragment());
                        } else {
                            loadFragment(new DashboardFragment());
                        }
                    } else {
                        loadFragment(new DashboardFragment());
                    }
                    showUI();
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    loadFragment(new DashboardFragment());
                    showUI();
                }
            });
        }
    }

    private void showUI() {
        loadingOverlay.setVisibility(View.GONE);
        bottomNavigationView.setVisibility(View.VISIBLE);
        fabAction.setVisibility(View.VISIBLE);
    }

    private void updateFabIcon() {
        if (User.ROLE_MEDICAL_WORKER.equals(userRole)) {
            fabAction.setIconResource(R.drawable.ic_camera_alt);
            fabAction.setContentDescription("Scan QR Code");
        } else {
            fabAction.setIconResource(R.drawable.ic_add);
            fabAction.setContentDescription("Book Appointment");
        }
    }

    private void loadFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
        if (fragmentManager.getFragments().size() > 0) {
            fragmentTransaction.setCustomAnimations(R.anim.fade_in, R.anim.fade_out);
        }
        fragmentTransaction.replace(R.id.fragment_container, fragment);
        fragmentTransaction.commit();
    }
}
