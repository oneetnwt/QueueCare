package com.stratex.queuecare;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.stratex.queuecare.models.Appointment;

public class WorkerDashboardFragment extends Fragment {

    private static final String TAG = "WorkerDashboard";

    private TextView userNameText;
    private TextView remainingPatientsCount, completedPatientsCount;
    private RecyclerView queueRecyclerView;
    private View skeletonQueue;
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
        
        FirebaseUser user = mAuth.getCurrentUser();

        userNameText = view.findViewById(R.id.userNameText);
        remainingPatientsCount = view.findViewById(R.id.remainingPatientsCount);
        completedPatientsCount = view.findViewById(R.id.completedPatientsCount);
        queueRecyclerView = view.findViewById(R.id.queueRecyclerView);
        skeletonQueue = view.findViewById(R.id.skeletonQueue);
        
        if (user != null) {
            String name = user.getDisplayName();
            if (name != null && !name.isEmpty()) {
                userNameText.setText(name);
            }
        }

        setupRecyclerView();
        fetchAppointments();

        return view;
    }

    private void setupRecyclerView() {
        queueList = new ArrayList<>();
        adapter = new WorkerQueueAdapter(queueList, appointment -> {
            // Optional: Handle item click to toggle status manually
            toggleAppointmentStatus(appointment);
        });
        queueRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        queueRecyclerView.setAdapter(adapter);
    }

    private void toggleAppointmentStatus(Appointment appointment) {
        String newStatus = "Waiting".equals(appointment.getStatus()) || "Upcoming".equals(appointment.getStatus()) ? "Done" : "Waiting";
        mDatabase.child("appointments").child(appointment.getId()).child("status").setValue(newStatus)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Status updated to " + newStatus, Toast.LENGTH_SHORT).show());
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
                        
                        // Treat both "Waiting" and "Upcoming" as pending patients for the worker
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

    /**
     * Called from DashboardActivity when a QR code is scanned.
     * Marks the specific appointment ID as "Done" in the database.
     */
    public void handleScanResult(String contents) {
        if (contents == null || contents.isEmpty()) return;

        // The scanned contents is the appointment ID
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
