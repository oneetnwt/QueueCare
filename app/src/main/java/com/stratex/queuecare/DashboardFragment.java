package com.stratex.queuecare;

import android.content.Intent;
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
import android.widget.TextView;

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
import com.stratex.queuecare.adapters.AnnouncementAdapter;
import com.stratex.queuecare.adapters.AppointmentAdapter;
import com.stratex.queuecare.models.Announcement;
import com.stratex.queuecare.models.Appointment;
import com.stratex.queuecare.models.User;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class DashboardFragment extends Fragment {

    private static final String TAG = "DashboardFragment";

    private TextView userNameText, upcomingCountText, daysLeftText, welcomeText;
    private RecyclerView announcementsRecyclerView, appointmentsRecyclerView;
    private View skeletonDashboard;
    private ImageView profileImage;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    private boolean isSkeletonHidden = false;
    private String currentUserName = "";
    private List<Appointment> appointmentsList = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable appointmentsTimeout = () -> {
        if (!isSkeletonHidden) {
            Log.w(TAG, "Appointments load timeout; hiding skeleton.");
            hideSkeleton();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        FirebaseUser user = mAuth.getCurrentUser();

        welcomeText = view.findViewById(R.id.welcomeText);
        userNameText = view.findViewById(R.id.userNameText);
        upcomingCountText = view.findViewById(R.id.upcomingCountText);
        daysLeftText = view.findViewById(R.id.daysLeftText);
        announcementsRecyclerView = view.findViewById(R.id.announcementsRecyclerView);
        appointmentsRecyclerView = view.findViewById(R.id.appointmentsRecyclerView);
        skeletonDashboard = view.findViewById(R.id.skeletonDashboard);
        profileImage = view.findViewById(R.id.profileImage);

        setGreeting();

        // Debug: Always ensure content is visible initially
        if (skeletonDashboard != null) {
            skeletonDashboard.setVisibility(View.GONE);
        }
        announcementsRecyclerView.setVisibility(View.VISIBLE);
        appointmentsRecyclerView.setVisibility(View.VISIBLE);
        isSkeletonHidden = true;

        if (user != null) {
            fetchUserData(user.getUid());
            fetchUserAppointments(user.getUid());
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

        view.findViewById(R.id.seeAllAnnouncements).setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), AllAnnouncementsActivity.class);
            startActivity(intent);
        });

        setupAnnouncements();
        return view;
    }

    private void hideSkeleton() {
        if (!isSkeletonHidden) {
            isSkeletonHidden = true;
            mainHandler.removeCallbacks(appointmentsTimeout);
            Log.d(TAG, "Hiding skeleton");
            if (skeletonDashboard != null) {
                skeletonDashboard.setVisibility(View.GONE);
                announcementsRecyclerView.setVisibility(View.VISIBLE);
                appointmentsRecyclerView.setVisibility(View.VISIBLE);
            }
        }
    }

    private void setGreeting() {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        String greeting = (hour < 12) ? "Good Morning," : (hour < 19) ? "Good Afternoon," : "Good Evening,";
        welcomeText.setText(greeting);
    }

    private void fetchUserData(String uid) {
        mDatabase.child("users").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    currentUserName = user.getFirstName() + " " + user.getLastName();
                    if (isAdded()) {
                        userNameText.setText(currentUserName);
                        updateProfileImage(user.getProfilePictureUrl());
                    }

                    // Update names for appointments if they loaded before user data
                    for (Appointment appt : appointmentsList) {
                        appt.setPatientName(currentUserName);
                    }
                    if (isAdded() && appointmentsRecyclerView.getAdapter() != null) {
                        appointmentsRecyclerView.getAdapter().notifyDataSetChanged();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "User data fetch cancelled: " + error.getMessage());
            }
        });
    }

    private void updateProfileImage(String base64) {
        if (base64 != null && !base64.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(base64, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                profileImage.setImageBitmap(decodedByte);
                profileImage.setPadding(0, 0, 0, 0);
            } catch (Exception e) {
                profileImage.setImageResource(R.drawable.ic_profile);
            }
        }
    }

    private void fetchUserAppointments(String uid) {
        // Changed to use direct listener on appointments for better reliability
        mDatabase.child("appointments").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mainHandler.removeCallbacks(appointmentsTimeout);
                appointmentsList.clear();
                int upcomingCount = 0;
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Appointment appointment = postSnapshot.getValue(Appointment.class);
                    // Filter locally by userId
                    if (appointment != null && uid.equals(postSnapshot.child("userId").getValue(String.class))) {
                        appointment.setId(postSnapshot.getKey());
                        appointment.setPatientName(currentUserName);
                        appointmentsList.add(appointment);
                        if ("Upcoming".equalsIgnoreCase(appointment.getStatus())) {
                            upcomingCount++;
                        }
                    }
                }

                sortAppointments(appointmentsList);

                if (isAdded()) {
                    upcomingCountText.setText(String.valueOf(upcomingCount));
                    updateWaitTime(appointmentsList);
                    displayAppointments(appointmentsList);
                }

                hideSkeleton();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                mainHandler.removeCallbacks(appointmentsTimeout);
                Log.e(TAG, "Appointments fetch cancelled: " + error.getMessage());
                hideSkeleton();
            }
        });
    }

    @Override
    public void onDestroyView() {
        mainHandler.removeCallbacks(appointmentsTimeout);
        super.onDestroyView();
    }

    private void displayAppointments(List<Appointment> appointments) {
        if (!isAdded())
            return;
        AppointmentAdapter adapter = new AppointmentAdapter(appointments);
        appointmentsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        appointmentsRecyclerView.setAdapter(adapter);
    }

    private void updateWaitTime(List<Appointment> appointments) {
        Appointment nextAppointment = null;
        for (Appointment appt : appointments) {
            if ("Upcoming".equalsIgnoreCase(appt.getStatus())) {
                nextAppointment = appt;
                break;
            }
        }

        if (nextAppointment == null) {
            daysLeftText.setText("No Appt");
            return;
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
            String currentYear = String.valueOf(Calendar.getInstance().get(Calendar.YEAR));
            Date appointmentDate = sdf.parse(nextAppointment.getDate() + " " + currentYear);
            Date today = new Date();

            if (appointmentDate != null) {
                long diff = appointmentDate.getTime() - today.getTime();
                long diffInDays = TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);
                daysLeftText.setText(diffInDays <= 0 ? "Today" : diffInDays == 1 ? "Tomorrow" : diffInDays + " Days");
            }
        } catch (ParseException e) {
            daysLeftText.setText("--");
        }
    }

    private void sortAppointments(List<Appointment> appointments) {
        final SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM hh:mm a", Locale.getDefault());
        Collections.sort(appointments, (a1, a2) -> {
            try {
                Date d1 = sdf.parse(a1.getDate() + " " + a1.getTime());
                Date d2 = sdf.parse(a2.getDate() + " " + a2.getTime());
                return (d1 == null || d2 == null) ? 0 : d1.compareTo(d2);
            } catch (ParseException e) {
                return 0;
            }
        });
    }

    private void setupAnnouncements() {
        mDatabase.child("announcements").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Announcement> announcements = new ArrayList<>();
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Announcement announcement = postSnapshot.getValue(Announcement.class);
                    if (announcement != null) {
                        announcement.setId(postSnapshot.getKey());
                        announcements.add(announcement);
                    }
                }

                // Show latest announcements first
                Collections.reverse(announcements);

                if (announcements.isEmpty()) {
                    announcements.add(new Announcement("Welcome", "Welcome to QueueCare!", "Today"));
                }

                if (isAdded()) {
                    AnnouncementAdapter adapter = new AnnouncementAdapter(announcements);
                    announcementsRecyclerView.setLayoutManager(
                            new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
                    announcementsRecyclerView.setAdapter(adapter);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Announcements fetch cancelled: " + error.getMessage());
            }
        });
    }
}
