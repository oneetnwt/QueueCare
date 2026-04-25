package com.stratex.queuecare;

import android.os.Bundle;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.stratex.queuecare.adapters.AnnouncementAdapter;
import com.stratex.queuecare.models.Announcement;

import java.util.ArrayList;
import java.util.List;

public class AllAnnouncementsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private List<Announcement> announcementList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_announcements);

        recyclerView = findViewById(R.id.announcementsRecyclerView);
        ImageView backBtn = findViewById(R.id.backBtn);

        backBtn.setOnClickListener(v -> finish());

        initData();

        // Reusing the same horizontal item for vertical list, or you could create a specific vertical one
        // For now, we'll use the redesigned horizontal item which looks good in a list too
        AnnouncementAdapter adapter = new AnnouncementAdapter(announcementList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void initData() {
        announcementList = new ArrayList<>();
        announcementList.add(new Announcement("Holiday Notice", "Please note that the clinic will be closed on April 22nd for a public holiday.", "April 22, 2026"));
        announcementList.add(new Announcement("New Service: Dental", "We are excited to announce our new dental checkup services starting next month.", "April 20, 2026"));
        announcementList.add(new Announcement("Health Tip", "Stay hydrated and get at least 8 hours of sleep for a healthy lifestyle.", "April 18, 2026"));
        announcementList.add(new Announcement("System Maintenance", "Our appointment booking system will be down for maintenance this Sunday.", "April 15, 2026"));
    }
}
