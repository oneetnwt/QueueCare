package com.stratex.queuecare;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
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
import java.util.concurrent.atomic.AtomicInteger;

public class DashboardFragment extends Fragment {

    private TextView userNameText, upcomingCountText, daysLeftText, welcomeText;
    private RecyclerView announcementsRecyclerView, appointmentsRecyclerView;
    private View skeletonDashboard;
    private ImageView profileImage;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private boolean appointmentsLoaded = false;
    private boolean announcementsLoaded = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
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
                                R.anim.slide_out_right
                        )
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

    private void checkLoadingComplete() {
        if (appointmentsLoaded && announcementsLoaded) {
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
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    userNameText.setText(user.getFirstName() + " " + user.getLastName());
                    
                    if (user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isEmpty()) {
                        try {
                            byte[] decodedString = Base64.decode(user.getProfilePictureUrl(), Base64.DEFAULT);
                            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                            profileImage.setImageBitmap(decodedByte);
                            profileImage.setPadding(0,0,0,0);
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

    private void fetchUserAppointments(String uid) {
        mDatabase.child("appointments").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Appointment> appointments = new ArrayList<>();
                int upcomingCount = 0;
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Appointment appointment = postSnapshot.getValue(Appointment.class);
                    if (appointment != null && uid.equals(postSnapshot.child("userId").getValue(String.class))) {
                        appointment.setId(postSnapshot.getKey());
                        appointments.add(appointment);
                        if ("Upcoming".equalsIgnoreCase(appointment.getStatus())) {
                            upcomingCount++;
                        }
                    }
                }
                
                sortAppointments(appointments);
                upcomingCountText.setText(String.valueOf(upcomingCount));
                updateWaitTime(appointments);

                if (appointments.isEmpty()) {
                    appointmentsLoaded = true;
                    checkLoadingComplete();
                    return;
                }

                // Pre-fetch names for all appointments to avoid the "No Name" flicker
                AtomicInteger pendingNames = new AtomicInteger(appointments.size());
                for (Appointment appt : appointments) {
                    if (appt.getUserId() != null) {
                        mDatabase.child("users").child(appt.getUserId()).addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot userSnapshot) {
                                String fName = userSnapshot.child("firstName").getValue(String.class);
                                String lName = userSnapshot.child("lastName").getValue(String.class);
                                appt.setPatientName((fName != null ? fName : "") + " " + (lName != null ? lName : ""));
                                
                                if (pendingNames.decrementAndGet() == 0) {
                                    displayAppointments(appointments);
                                }
                            }
                            @Override public void onCancelled(@NonNull DatabaseError error) {
                                if (pendingNames.decrementAndGet() == 0) {
                                    displayAppointments(appointments);
                                }
                            }
                        });
                    } else {
                        if (pendingNames.decrementAndGet() == 0) {
                            displayAppointments(appointments);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                appointmentsLoaded = true;
                checkLoadingComplete();
            }
        });
    }

    private void displayAppointments(List<Appointment> appointments) {
        if (!isAdded()) return;
        AppointmentAdapter adapter = new AppointmentAdapter(appointments);
        appointmentsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        appointmentsRecyclerView.setAdapter(adapter);
        
        appointmentsLoaded = true;
        checkLoadingComplete();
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
                long diffInMillies = appointmentDate.getTime() - today.getTime();
                long diffInDays = TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS);

                if (diffInDays < 0) {
                    daysLeftText.setText("Today");
                } else if (diffInDays == 0) {
                    daysLeftText.setText("Today");
                } else if (diffInDays == 1) {
                    daysLeftText.setText("Tomorrow");
                } else {
                    daysLeftText.setText(diffInDays + " Days");
                }
            }
        } catch (ParseException e) {
            daysLeftText.setText("--");
        }
    }

    private void sortAppointments(List<Appointment> appointments) {
        final SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM hh:mm a", Locale.getDefault());
        Collections.sort(appointments, new Comparator<Appointment>() {
            @Override
            public int compare(Appointment a1, Appointment a2) {
                try {
                    Date date1 = sdf.parse(a1.getDate() + " " + a1.getTime());
                    Date date2 = sdf.parse(a2.getDate() + " " + a2.getTime());
                    if (date1 == null || date2 == null) return 0;
                    return date1.compareTo(date2);
                } catch (ParseException e) {
                    return 0;
                }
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
                        announcements.add(announcement);
                    }
                }
                
                if (announcements.isEmpty()) {
                    announcements.add(new Announcement("Welcome", "Welcome to QueueCare!", "Today"));
                }

                AnnouncementAdapter adapter = new AnnouncementAdapter(announcements);
                announcementsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
                announcementsRecyclerView.setAdapter(adapter);

                announcementsLoaded = true;
                checkLoadingComplete();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { 
                announcementsLoaded = true;
                checkLoadingComplete();
            }
        });
    }
}
