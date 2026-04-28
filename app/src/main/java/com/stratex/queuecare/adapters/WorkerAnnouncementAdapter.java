package com.stratex.queuecare.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.stratex.queuecare.R;
import com.stratex.queuecare.models.Announcement;

import java.util.List;

public class WorkerAnnouncementAdapter extends RecyclerView.Adapter<WorkerAnnouncementAdapter.ViewHolder> {

    private List<Announcement> announcementList;
    private OnAnnouncementActionListener listener;

    public interface OnAnnouncementActionListener {
        void onEdit(Announcement announcement);
        void onDelete(Announcement announcement);
    }

    public WorkerAnnouncementAdapter(List<Announcement> announcementList, OnAnnouncementActionListener listener) {
        this.announcementList = announcementList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_worker_announcement, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Announcement announcement = announcementList.get(position);
        holder.title.setText(announcement.getTitle());
        holder.content.setText(announcement.getContent());
        holder.date.setText("Posted on " + announcement.getDate());

        holder.optionsBtn.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(v.getContext(), v);
            popup.getMenu().add("Edit");
            popup.getMenu().add("Delete");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getTitle().equals("Edit")) {
                    listener.onEdit(announcement);
                } else if (item.getTitle().equals("Delete")) {
                    listener.onDelete(announcement);
                }
                return true;
            });
            popup.show();
        });
    }

    @Override
    public int getItemCount() {
        return announcementList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, content, date;
        ImageView optionsBtn;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.announcementTitle);
            content = itemView.findViewById(R.id.announcementContent);
            date = itemView.findViewById(R.id.announcementDate);
            optionsBtn = itemView.findViewById(R.id.optionsBtn);
        }
    }
}
