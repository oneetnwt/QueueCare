package com.stratex.queuecare;

import android.app.AlertDialog;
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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.adapters.WorkerAnnouncementAdapter;
import com.stratex.queuecare.models.Announcement;
import com.stratex.queuecare.models.Appointment;
import com.stratex.queuecare.models.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WorkerDashboardFragment extends Fragment implements WorkerAnnouncementAdapter.OnAnnouncementActionListener {

    private static final String TAG = "WorkerDashboard";

    private TextView userNameText, welcomeText;
    private TextView remainingPatientsCount, completedPatientsCount;
    private RecyclerView queueRecyclerView, announcementsRecyclerView;
    private View skeletonQueue;
    private ImageView profileImage;
    private View btnMakeAnnouncement;
    private WorkerQueueAdapter queueAdapter;
    private WorkerAnnouncementAdapter announcementAdapter;
    private List<Appointment> queueList;
    private List<Announcement> announcementList;
    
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
        announcementsRecyclerView = view.findViewById(R.id.announcementsRecyclerView);
        skeletonQueue = view.findViewById(R.id.skeletonQueue);
        profileImage = view.findViewById(R.id.profileImage);
        btnMakeAnnouncement = view.findViewById(R.id.btnMakeAnnouncement);
        
        setGreeting();

        if (firebaseUser != null) {
            fetchUserData(firebaseUser.getUid());
        }

        profileImage.setOnClickListener(v -> {
            View profileContainer = getActivity().findViewById(R.id.profile_container);
            if (profileContainer != null) {
                profileContainer.setVisibility(View.VISIBLE);
                getParentFragmentManager().beginTransaction()
                        .setCustomAnimations(R.anim.slide_in_right, 0, 0, R.anim.slide_out_right)
                        .replace(R.id.profile_container, new ProfileFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });

        btnMakeAnnouncement.setOnClickListener(v -> showAnnouncementDialog(null));

        view.findViewById(R.id.seeAllAnnouncements).setOnClickListener(v -> {
            getParentFragmentManager().beginTransaction()
                    .setCustomAnimations(R.anim.slide_in_right, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_right)
                    .replace(R.id.fragment_container, new WorkerAnnouncementsFragment())
                    .addToBackStack(null)
                    .commit();
        });

        setupRecyclerViews();
        fetchAppointments();
        fetchAnnouncements();

        return view;
    }

    private void setupRecyclerViews() {
        // Queue RecyclerView
        queueList = new ArrayList<>();
        queueAdapter = new WorkerQueueAdapter(queueList, appointment -> {});
        queueRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        queueRecyclerView.setAdapter(queueAdapter);

        // Announcements RecyclerView (Horizontal like user dashboard)
        announcementList = new ArrayList<>();
        announcementAdapter = new WorkerAnnouncementAdapter(announcementList, this);
        announcementsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        announcementsRecyclerView.setAdapter(announcementAdapter);
    }

    private void fetchAnnouncements() {
        mDatabase.child("announcements").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                announcementList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Announcement announcement = ds.getValue(Announcement.class);
                    if (announcement != null) {
                        announcement.setId(ds.getKey());
                        announcementList.add(announcement);
                    }
                }
                Collections.reverse(announcementList);
                announcementAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showAnnouncementDialog(@Nullable Announcement announcement) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_make_announcement, null);
        AlertDialog dialog = new AlertDialog.Builder(getContext(), R.style.CustomAlertDialog)
                .setView(dialogView)
                .create();

        TextInputEditText etTitle = dialogView.findViewById(R.id.etAnnouncementTitle);
        TextInputEditText etContent = dialogView.findViewById(R.id.etAnnouncementContent);
        ChipGroup chipGroup = dialogView.findViewById(R.id.chipGroupDuration);
        MaterialButton btnPost = dialogView.findViewById(R.id.btnPostAnnouncement);

        if (announcement != null) {
            etTitle.setText(announcement.getTitle());
            etContent.setText(announcement.getContent());
            btnPost.setText("Update Announcement");
        }

        btnPost.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String content = etContent.getText().toString().trim();

            if (title.isEmpty() || content.isEmpty()) {
                Toast.makeText(getContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            int selectedChipId = chipGroup.getCheckedChipId();
            int days = 3;
            if (selectedChipId == R.id.chip1Day) days = 1;
            else if (selectedChipId == R.id.chip3Days) days = 3;
            else if (selectedChipId == R.id.chip7Days) days = 7;
            else if (selectedChipId == R.id.chip30Days) days = 30;

            if (announcement == null) {
                postAnnouncement(title, content, days);
            } else {
                updateAnnouncement(announcement.getId(), title, content, days);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    private void postAnnouncement(String title, String content, int days) {
        String id = mDatabase.child("announcements").push().getKey();
        if (id == null) return;
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        String dateStr = sdf.format(new Date());
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, days);
        Announcement newAnnouncement = new Announcement(title, content, dateStr, calendar.getTimeInMillis());
        newAnnouncement.setId(id);
        mDatabase.child("announcements").child(id).setValue(newAnnouncement);
    }

    private void updateAnnouncement(String id, String title, String content, int days) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        String dateStr = sdf.format(new Date());
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, days);
        mDatabase.child("announcements").child(id).child("title").setValue(title);
        mDatabase.child("announcements").child(id).child("content").setValue(content);
        mDatabase.child("announcements").child(id).child("date").setValue(dateStr);
        mDatabase.child("announcements").child(id).child("expiryTimestamp").setValue(calendar.getTimeInMillis());
    }

    @Override
    public void onEdit(Announcement announcement) {
        showAnnouncementDialog(announcement);
    }

    @Override
    public void onDelete(Announcement announcement) {
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Announcement")
                .setMessage("Delete this announcement?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    mDatabase.child("announcements").child(announcement.getId()).removeValue();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setGreeting() {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        welcomeText.setText((hour < 12) ? "Good Morning," : (hour < 19) ? "Good Afternoon," : "Good Evening,");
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
                            profileImage.setImageBitmap(decodedByte);
                            profileImage.setPadding(0, 0, 0, 0);
                        } catch (Exception e) {}
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void fetchAppointments() {
        mDatabase.child("appointments").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                queueList.clear();
                int waitingCount = 0;
                int doneCount = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Appointment appointment = ds.getValue(Appointment.class);
                    if (appointment != null) {
                        appointment.setId(ds.getKey());
                        queueList.add(appointment);
                        if ("Waiting".equals(appointment.getStatus()) || "Upcoming".equals(appointment.getStatus())) {
                            waitingCount++;
                        } else if ("Done".equals(appointment.getStatus())) {
                            doneCount++;
                        }
                    }
                }
                Collections.reverse(queueList);
                queueAdapter.notifyDataSetChanged();
                remainingPatientsCount.setText(String.valueOf(waitingCount));
                completedPatientsCount.setText(String.valueOf(doneCount));
                if (!isDataLoaded) {
                    isDataLoaded = true;
                    if (skeletonQueue != null) skeletonQueue.setVisibility(View.GONE);
                    queueRecyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    public void handleScanResult(String contents) {
        if (contents == null || contents.isEmpty()) return;
        mDatabase.child("appointments").child(contents).child("status").setValue("Done")
            .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Verified", Toast.LENGTH_SHORT).show());
    }
}
