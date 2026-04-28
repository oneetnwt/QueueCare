package com.stratex.queuecare;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.models.Appointment;
import com.stratex.queuecare.models.User;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public class WorkerDashboardFragment extends Fragment {

    private static final String TAG = "WorkerDashboard";

    private TextView userNameText, welcomeText;
    private TextView remainingPatientsCount, completedPatientsCount;
    private RecyclerView queueRecyclerView;
    private View skeletonQueue;
    private ImageView profileImage;
    private WorkerQueueAdapter adapter;
    private List<Appointment> queueList;
    
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private boolean isDataLoaded = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_worker_dashboard, container, false);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        
        FirebaseUser firebaseUser = mAuth.getCurrentUser();

        welcomeText = view.findViewById(R.id.welcomeText);
        userNameText = view.findViewById(R.id.userNameText);
        remainingPatientsCount = view.findViewById(R.id.remainingPatientsCount);
        completedPatientsCount = view.findViewById(R.id.completedPatientsCount);
        queueRecyclerView = view.findViewById(R.id.queueRecyclerView);
        skeletonQueue = view.findViewById(R.id.skeletonQueue);
        profileImage = view.findViewById(R.id.profileImage);
        
        setGreeting();

        if (firebaseUser != null) {
            fetchUserData(firebaseUser.getUid());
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
                                R.anim.slide_out_right
                        )
                        .replace(R.id.profile_container, new ProfileFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });

        setupRecyclerView();
        fetchAppointments();

        return view;
    }

    private void setGreeting() {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        String greeting;

        if (hour >= 0 && hour < 12) {
            greeting = "Good Morning,";
        } else if (hour >= 12 && hour < 19) {
            greeting = "Good Afternoon,";
        } else {
            greeting = "Good Evening,";
        }
        welcomeText.setText(greeting);
    }

    private void fetchUserData(String uid) {
        mDatabase.child("users").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    userNameText.setText(user.getFirstName() + " " + user.getLastName());
                    
                    if (user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isEmpty()) {
                        try {
                            byte[] decodedString = Base64.decode(user.getProfilePictureUrl(), Base64.NO_WRAP);
                            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                            if (decodedByte != null) {
                                profileImage.setImageBitmap(decodedByte);
                                profileImage.setPadding(0, 0, 0, 0);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error decoding profile picture", e);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error fetching user data", error.toException());
            }
        });
    }

    private void setupRecyclerView() {
        queueList = new ArrayList<>();
        // Fixed: Click listener removed so status doesn't toggle when clicked
        adapter = new WorkerQueueAdapter(queueList, appointment -> {
            // Do nothing on click as requested
        });
        queueRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        queueRecyclerView.setAdapter(adapter);
    }

    private void fetchAppointments() {
        mDatabase.child("appointments").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                queueList.clear();
                int waitingCount = 0;
                int doneCount = 0;
                
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Appointment appointment = dataSnapshot.getValue(Appointment.class);
                    if (appointment != null) {
                        appointment.setId(dataSnapshot.getKey());
                        queueList.add(appointment);
                        
                        if ("Waiting".equals(appointment.getStatus()) || "Upcoming".equals(appointment.getStatus())) {
                            waitingCount++;
                        } else if ("Done".equals(appointment.getStatus())) {
                            doneCount++;
                        }
                    }
                }
                
                Collections.reverse(queueList);
                adapter.notifyDataSetChanged();
                
                remainingPatientsCount.setText(String.valueOf(waitingCount));
                completedPatientsCount.setText(String.valueOf(doneCount));

                if (!isDataLoaded) {
                    isDataLoaded = true;
                    if (skeletonQueue != null) {
                        skeletonQueue.setVisibility(View.GONE);
                        queueRecyclerView.setVisibility(View.VISIBLE);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Database error: " + error.getMessage());
                if (!isDataLoaded) {
                    isDataLoaded = true;
                    if (skeletonQueue != null) {
                        skeletonQueue.setVisibility(View.GONE);
                        queueRecyclerView.setVisibility(View.VISIBLE);
                    }
                }
            }
        });
    }

    public void handleScanResult(String contents) {
        if (contents == null || contents.isEmpty()) return;

        mDatabase.child("appointments").child(contents).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    mDatabase.child("appointments").child(contents).child("status").setValue("Done")
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(getContext(), "Appointment Verified: Marked as Done", Toast.LENGTH_LONG).show();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(getContext(), "Failed to update appointment", Toast.LENGTH_SHORT).show();
                        });
                } else {
                    Toast.makeText(getContext(), "Invalid QR Code: Appointment not found", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "Database error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
