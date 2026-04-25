package com.stratex.queuecare.adapters;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.imageview.ShapeableImageView;
import com.stratex.queuecare.ChatActivity;
import com.stratex.queuecare.PatientChat;
import com.stratex.queuecare.R;

import java.util.List;

public class MedicalWorkerHorizontalAdapter extends RecyclerView.Adapter<MedicalWorkerHorizontalAdapter.ViewHolder> {

    private List<PatientChat> workers;

    public MedicalWorkerHorizontalAdapter(List<PatientChat> workers) {
        this.workers = workers;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_medical_worker_horizontal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PatientChat worker = workers.get(position);
        
        // Handle names like "Dr. Jeff" (first name only for compact UI)
        String fullName = worker.getPatientName();
        if (fullName != null && !fullName.isEmpty()) {
            String[] parts = fullName.split(" ");
            holder.name.setText(parts[0]);
        }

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
            Intent intent = new Intent(v.getContext(), ChatActivity.class);
            intent.putExtra("otherUserId", worker.getOtherUserId());
            intent.putExtra("name", worker.getPatientName());
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return workers.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView image;
        TextView name;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.workerImage);
            name = itemView.findViewById(R.id.workerName);
        }
    }
}
