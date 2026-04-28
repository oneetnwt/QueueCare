package com.stratex.queuecare;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.adapters.AppointmentAdapter;
import com.stratex.queuecare.models.Appointment;
import com.stratex.queuecare.models.User;

import java.util.ArrayList;
import java.util.List;

public class AppointmentsFragment extends Fragment {

    private static final String TAG = "AppointmentsFragment";

    private RecyclerView appointmentsRecyclerView;
    private LinearLayout noDataLayout;
    private View skeletonAppointments;
    private AppointmentAdapter adapter;
    private List<Appointment> allAppointments;
    private List<Appointment> filteredAppointments;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private ImageView profileImage;
    private int currentTab = 0; // 0 for Upcoming, 1 for Past/Done
    private boolean isDataLoaded = false;
    private String userRole = User.ROLE_USER;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable loadTimeout = () -> {
        if (!isDataLoaded) {
            Log.w(TAG, "Appointments load timeout; showing empty state.");
            isDataLoaded = true;
            if (skeletonAppointments != null) {
                skeletonAppointments.setVisibility(View.GONE);
            }
            if (noDataLayout != null) {
                noDataLayout.setVisibility(View.VISIBLE);
            }
            if (appointmentsRecyclerView != null) {
                appointmentsRecyclerView.setVisibility(View.GONE);
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_appointments, container, false);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        FirebaseUser user = mAuth.getCurrentUser();

        TabLayout tabLayout = view.findViewById(R.id.appointmentTabs);
        appointmentsRecyclerView = view.findViewById(R.id.appointmentsRecyclerView);
        noDataLayout = view.findViewById(R.id.noDataLayout);
        skeletonAppointments = view.findViewById(R.id.skeletonAppointments);
        profileImage = view.findViewById(R.id.profileImageSmall);

        allAppointments = new ArrayList<>();
        filteredAppointments = new ArrayList<>();
        adapter = new AppointmentAdapter(filteredAppointments);
        appointmentsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        appointmentsRecyclerView.setAdapter(adapter);

        if (user != null) {
            checkUserRoleAndFetch(user.getUid());
            fetchUserData(user.getUid());
        }

        profileImage.setOnClickListener(v -> {
            View profileContainer = getActivity().findViewById(R.id.profile_container);
            if (profileContainer != null) {
                profileContainer.setVisibility(View.VISIBLE);
                getParentFragmentManager().beginTransaction()
                        .setCustomAnimations(
                                R.anim.slide_in_right,
                                0,
                                0,
                                R.anim.slide_out_right)
                        .replace(R.id.profile_container, new ProfileFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                filterAppointments();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        mainHandler.postDelayed(loadTimeout, 6000);

        return view;
    }

    private void checkUserRoleAndFetch(String uid) {
        mDatabase.child("users").child(uid).child("role").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String role = snapshot.getValue(String.class);
                if (role != null) {
                    userRole = role;
                    // Fix: Set the role to the adapter so it knows whether to show QR or not
                    if (adapter != null) {
                        adapter.setUserRole(userRole);
                    }
                }
                fetchAppointments(uid);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                fetchAppointments(uid);
            }
        });
    }

    private void fetchUserData(String uid) {
        mDatabase.child("users").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null && isAdded()) {
                    if (user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isEmpty()) {
                        try {
                            byte[] imageBytes = Base64.decode(user.getProfilePictureUrl(), Base64.NO_WRAP);
                            Bitmap decodedByte = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
                            if (decodedByte != null) {
                                profileImage.setImageBitmap(decodedByte);
                                profileImage.setPadding(0, 0, 0, 0);
                            }
                        } catch (Exception e) {
                            profileImage.setImageResource(R.drawable.ic_profile);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void fetchAppointments(String uid) {
        mDatabase.child("appointments").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mainHandler.removeCallbacks(loadTimeout);
                allAppointments.clear();
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Appointment appointment = postSnapshot.getValue(Appointment.class);
                    if (appointment != null) {
                        appointment.setId(postSnapshot.getKey());

                        if (User.ROLE_MEDICAL_WORKER.equalsIgnoreCase(userRole)
                                || "health_worker".equalsIgnoreCase(userRole)) {
                            // Worker sees all appointments for the clinic
                            allAppointments.add(appointment);
                        } else {
                            // Patient sees only their own
                            String apptUserId = postSnapshot.child("userId").getValue(String.class);
                            if (uid.equals(apptUserId)) {
                                allAppointments.add(appointment);
                            }
                        }
                    }
                }
                isDataLoaded = true;
                if (skeletonAppointments != null) {
                    skeletonAppointments.setVisibility(View.GONE);
                }
                filterAppointments();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                mainHandler.removeCallbacks(loadTimeout);
                isDataLoaded = true;
                if (skeletonAppointments != null) {
                    skeletonAppointments.setVisibility(View.GONE);
                }
                filterAppointments();
            }
        });
    }

    private void filterAppointments() {
        if (appointmentsRecyclerView == null || noDataLayout == null)
            return;

        filteredAppointments.clear();
        for (Appointment appt : allAppointments) {
            String status = appt.getStatus();
            if (currentTab == 0) {
                // Tab: Upcoming / Waiting
                if (User.ROLE_MEDICAL_WORKER.equalsIgnoreCase(userRole) || "health_worker".equalsIgnoreCase(userRole)) {
                    if ("Waiting".equalsIgnoreCase(status) || "Upcoming".equalsIgnoreCase(status)) {
                        filteredAppointments.add(appt);
                    }
                } else {
                    if ("Upcoming".equalsIgnoreCase(status) || "Waiting".equalsIgnoreCase(status)) {
                        filteredAppointments.add(appt);
                    }
                }
            } else {
                // Tab: Past / Done
                if ("Done".equalsIgnoreCase(status) || "Completed".equalsIgnoreCase(status)) {
                    filteredAppointments.add(appt);
                }
            }
        }

        if (isDataLoaded) {
            if (skeletonAppointments != null) {
                skeletonAppointments.setVisibility(View.GONE);
            }

            if (filteredAppointments.isEmpty()) {
                noDataLayout.setVisibility(View.VISIBLE);
                appointmentsRecyclerView.setVisibility(View.GONE);
            } else {
                noDataLayout.setVisibility(View.GONE);
                appointmentsRecyclerView.setVisibility(View.VISIBLE);
            }
        }

        adapter.notifyDataSetChanged();
    }

    @Override
    public void onDestroyView() {
        mainHandler.removeCallbacks(loadTimeout);
        super.onDestroyView();
    }
}
