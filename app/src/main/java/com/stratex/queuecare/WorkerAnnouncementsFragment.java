package com.stratex.queuecare;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.adapters.WorkerAnnouncementAdapter;
import com.stratex.queuecare.models.Announcement;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WorkerAnnouncementsFragment extends Fragment implements WorkerAnnouncementAdapter.OnAnnouncementActionListener {

    private RecyclerView recyclerView;
    private WorkerAnnouncementAdapter adapter;
    private List<Announcement> announcementList;
    private DatabaseReference mDatabase;
    private FloatingActionButton fabAdd;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_worker_announcements, container, false);

        mDatabase = FirebaseDatabase.getInstance().getReference().child("announcements");
        
        recyclerView = view.findViewById(R.id.announcementsRecyclerView);
        fabAdd = view.findViewById(R.id.fabAddAnnouncement);
        
        view.findViewById(R.id.backBtn).setOnClickListener(v -> getParentFragmentManager().popBackStack());

        setupRecyclerView();
        fetchAnnouncements();

        fabAdd.setOnClickListener(v -> showAnnouncementDialog(null));

        return view;
    }

    private void setupRecyclerView() {
        announcementList = new ArrayList<>();
        adapter = new WorkerAnnouncementAdapter(announcementList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
    }

    private void fetchAnnouncements() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                announcementList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Announcement announcement = ds.getValue(Announcement.class);
                    if (announcement != null) {
                        announcement.setId(ds.getKey());
                        announcementList.add(announcement);
                    }
                }
                Collections.reverse(announcementList);
                adapter.notifyDataSetChanged();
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
        String id = mDatabase.push().getKey();
        if (id == null) return;

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        String dateStr = sdf.format(new Date());

        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, days);
        long expiry = calendar.getTimeInMillis();

        Announcement newAnnouncement = new Announcement(title, content, dateStr, expiry);
        newAnnouncement.setId(id);
        mDatabase.child(id).setValue(newAnnouncement);
    }

    private void updateAnnouncement(String id, String title, String content, int days) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        String dateStr = sdf.format(new Date());

        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, days);
        long expiry = calendar.getTimeInMillis();

        mDatabase.child(id).child("title").setValue(title);
        mDatabase.child(id).child("content").setValue(content);
        mDatabase.child(id).child("date").setValue(dateStr);
        mDatabase.child(id).child("expiryTimestamp").setValue(expiry);
    }

    @Override
    public void onEdit(Announcement announcement) {
        showAnnouncementDialog(announcement);
    }

    @Override
    public void onDelete(Announcement announcement) {
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Announcement")
                .setMessage("Are you sure you want to delete this announcement?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    mDatabase.child(announcement.getId()).removeValue()
                            .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Deleted", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() != null) {
            BottomNavigationView nav = getActivity().findViewById(R.id.bottomNavigation);
            View fab = getActivity().findViewById(R.id.fab_book);
            if (nav != null) nav.setVisibility(View.GONE);
            if (fab != null) fab.setVisibility(View.GONE);
        }
    }
}
