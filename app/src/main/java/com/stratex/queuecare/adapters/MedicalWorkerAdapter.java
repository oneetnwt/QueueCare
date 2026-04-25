package com.stratex.queuecare.adapters;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.stratex.queuecare.R;
import com.stratex.queuecare.models.User;

import java.util.List;

public class MedicalWorkerAdapter extends RecyclerView.Adapter<MedicalWorkerAdapter.ViewHolder> {

    private List<User> workerList;
    private OnWorkerClickListener listener;

    public interface OnWorkerClickListener {
        void onWorkerClick(User user);
    }

    public MedicalWorkerAdapter(List<User> workerList, OnWorkerClickListener listener) {
        this.workerList = workerList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_medical_worker, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User worker = workerList.get(position);
        holder.name.setText(worker.getFirstName());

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
            if (listener != null) {
                listener.onWorkerClick(worker);
            }
        });
    }

    @Override
    public int getItemCount() {
        return workerList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView name;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.workerImage);
            name = itemView.findViewById(R.id.workerName);
        }
    }
}
