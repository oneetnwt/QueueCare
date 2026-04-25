package com.stratex.queuecare;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AnnouncementDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_announcement_detail);

        ImageView backBtn = findViewById(R.id.backBtn);
        TextView titleText = findViewById(R.id.detailTitle);
        TextView dateText = findViewById(R.id.detailDate);
        TextView contentText = findViewById(R.id.detailContent);

        backBtn.setOnClickListener(v -> finish());

        // Get data from intent
        String title = getIntent().getStringExtra("title");
        String date = getIntent().getStringExtra("date");
        String content = getIntent().getStringExtra("content");

        titleText.setText(title);
        dateText.setText(date);
        contentText.setText(content);
    }
}
