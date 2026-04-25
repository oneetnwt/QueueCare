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

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.models.User;

import java.util.ArrayList;
import java.util.List;

public class AllWorkersActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private List<User> workerList;
    private WorkerListAdapter adapter;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_workers);

        mDatabase = FirebaseDatabase.getInstance().getReference();
        recyclerView = findViewById(R.id.workersRecyclerView);
        ImageView backBtn = findViewById(R.id.backBtn);

        backBtn.setOnClickListener(v -> finish());

        workerList = new ArrayList<>();
        adapter = new WorkerListAdapter(workerList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fetchAllWorkers();
    }

    private void fetchAllWorkers() {
        mDatabase.child("users").orderByChild("role").equalTo(User.ROLE_MEDICAL_WORKER)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        workerList.clear();
                        for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                            User worker = postSnapshot.getValue(User.class);
                            if (worker != null) {
                                workerList.add(worker);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private class WorkerListAdapter extends RecyclerView.Adapter<WorkerListAdapter.ViewHolder> {
        private List<User> workers;

        WorkerListAdapter(List<User> workers) {
            this.workers = workers;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient_chat, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            User worker = workers.get(position);
            holder.name.setText(worker.getFirstName() + " " + worker.getLastName());
            holder.lastMsg.setText(worker.getEmail()); // Show email as secondary info
            holder.time.setVisibility(View.GONE);
            holder.unreadIndicator.setVisibility(View.GONE);

            if (worker.getProfilePictureUrl() != null && !worker.getProfilePictureUrl().isEmpty()) {
                try {
                    byte[] decodedString = Base64.decode(worker.getProfilePictureUrl(), Base64.NO_WRAP);
                    Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                    holder.image.setImageBitmap(decodedByte);
                } catch (Exception e) {
                    holder.image.setImageResource(R.drawable.ic_profile);
                }
            } else {
                holder.image.setImageResource(R.drawable.ic_profile);
            }

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(AllWorkersActivity.this, ChatActivity.class);
                intent.putExtra("name", worker.getFirstName() + " " + worker.getLastName());
                intent.putExtra("otherUserId", worker.getUid());
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return workers.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView image;
            TextView name, lastMsg, time;
            View unreadIndicator;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                image = itemView.findViewById(R.id.patientImage);
                name = itemView.findViewById(R.id.patientName);
                lastMsg = itemView.findViewById(R.id.lastMessage);
                time = itemView.findViewById(R.id.chatTime);
                unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
            }
        }
    }
}
