package com.stratex.queuecare;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.stratex.queuecare.models.Appointment;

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
        holder.patientName.setText(appointment.getPatientName()); // Assuming Appointment model has getPatientName or getServiceName is used as placeholder
        holder.serviceName.setText(appointment.getServiceName());
        holder.timeText.setText(appointment.getTime());
        holder.statusText.setText(appointment.getStatus());

        if ("Done".equals(appointment.getStatus())) {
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
        View statusIndicator;
        TextView patientName, serviceName, timeText, statusText;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            statusIndicator = itemView.findViewById(R.id.statusIndicator);
            patientName = itemView.findViewById(R.id.patientName);
            serviceName = itemView.findViewById(R.id.serviceName);
            timeText = itemView.findViewById(R.id.timeText);
            statusText = itemView.findViewById(R.id.statusText);
        }
    }
}
