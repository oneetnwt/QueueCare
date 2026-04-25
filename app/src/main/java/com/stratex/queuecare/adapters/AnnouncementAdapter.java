package com.stratex.queuecare.adapters;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.stratex.queuecare.AnnouncementDetailActivity;
import com.stratex.queuecare.R;
import com.stratex.queuecare.models.Announcement;

import java.util.List;

public class AnnouncementAdapter extends RecyclerView.Adapter<AnnouncementAdapter.ViewHolder> {

    private List<Announcement> announcementList;

    public AnnouncementAdapter(List<Announcement> announcementList) {
        this.announcementList = announcementList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_announcement, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Announcement announcement = announcementList.get(position);
        holder.title.setText(announcement.getTitle());
        holder.content.setText(announcement.getContent());
        holder.date.setText(announcement.getDate());

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), AnnouncementDetailActivity.class);
            intent.putExtra("title", announcement.getTitle());
            intent.putExtra("date", announcement.getDate());
            intent.putExtra("content", announcement.getContent());
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return announcementList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, content, date;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.announcementTitle);
            content = itemView.findViewById(R.id.announcementContent);
            date = itemView.findViewById(R.id.announcementDate);
        }
    }
}
