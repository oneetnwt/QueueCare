package com.stratex.queuecare;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.models.Appointment;
import com.facebook.shimmer.ShimmerFrameLayout;

import java.util.List;

public class WorkerQueueAdapter extends RecyclerView.Adapter<WorkerQueueAdapter.ViewHolder> {

    private List<Appointment> queueList;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Appointment appointment);
    }

    public WorkerQueueAdapter(List<Appointment> queueList, OnItemClickListener listener) {
        this.queueList = queueList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_worker_queue, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Appointment appointment = queueList.get(position);
        
        // Dynamic fetch of Patient Name from users node
        if (appointment.getUserId() != null) {
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(appointment.getUserId());
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        String firstName = snapshot.child("firstName").getValue(String.class);
                        String lastName = snapshot.child("lastName").getValue(String.class);
                        String fullName = (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
                        
                        holder.patientName.setText(fullName.trim().isEmpty() ? "Patient" : fullName);
                        appointment.setPatientName(fullName);
                        
                        // Hide skeleton and show actual content together
                        holder.showActualContent();
                    } else {
                        holder.patientName.setText("Unknown Patient");
                        holder.showActualContent();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    holder.patientName.setText("Error Loading");
                    holder.showActualContent();
                }
            });
        } else {
            holder.patientName.setText(appointment.getPatientName() != null ? appointment.getPatientName() : "No Name");
            holder.showActualContent();
        }

        holder.serviceName.setText(appointment.getServiceName());
        holder.timeText.setText(appointment.getTime());
        holder.statusText.setText(appointment.getStatus());

        if ("Done".equals(appointment.getStatus()) || "Completed".equals(appointment.getStatus())) {
            holder.statusIndicator.setBackgroundColor(holder.itemView.getContext().getColor(R.color.success_green));
            holder.statusText.setBackgroundResource(R.drawable.bg_status_done);
            holder.statusText.setTextColor(holder.itemView.getContext().getColor(R.color.success_green));
        } else {
            holder.statusIndicator.setBackgroundColor(holder.itemView.getContext().getColor(R.color.primary_orange));
            holder.statusText.setBackgroundResource(R.drawable.bg_status_waiting);
            holder.statusText.setTextColor(holder.itemView.getContext().getColor(R.color.primary_orange));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(appointment);
            }
        });
    }

    @Override
    public int getItemCount() {
        return queueList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View statusIndicator, skeletonIndicator, skeletonName, skeletonService;
        TextView patientName, serviceName, timeText, statusText;
        ShimmerFrameLayout shimmerView;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            shimmerView = itemView.findViewById(R.id.shimmerView);
            
            // Actual Content
            statusIndicator = itemView.findViewById(R.id.statusIndicator);
            patientName = itemView.findViewById(R.id.patientName);
            serviceName = itemView.findViewById(R.id.serviceName);
            timeText = itemView.findViewById(R.id.timeText);
            statusText = itemView.findViewById(R.id.statusText);
            
            // Skeleton Views
            skeletonIndicator = itemView.findViewById(R.id.skeletonIndicator);
            skeletonName = itemView.findViewById(R.id.skeletonName);
            skeletonService = itemView.findViewById(R.id.skeletonService);
        }

        void showActualContent() {
            shimmerView.stopShimmer();
            shimmerView.setShimmer(null);
            
            skeletonIndicator.setVisibility(View.GONE);
            skeletonName.setVisibility(View.GONE);
            skeletonService.setVisibility(View.GONE);
            
            statusIndicator.setVisibility(View.VISIBLE);
            patientName.setVisibility(View.VISIBLE);
            serviceName.setVisibility(View.VISIBLE);
            timeText.setVisibility(View.VISIBLE);
            statusText.setVisibility(View.VISIBLE);
        }
    }
}
