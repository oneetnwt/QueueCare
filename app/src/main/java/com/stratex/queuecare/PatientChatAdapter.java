package com.stratex.queuecare;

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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PatientChatAdapter extends RecyclerView.Adapter<PatientChatAdapter.ViewHolder> {

    private List<PatientChat> chatList;

    public PatientChatAdapter(List<PatientChat> chatList) {
        this.chatList = chatList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient_chat, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PatientChat chat = chatList.get(position);
        holder.name.setText(chat.getPatientName());
        holder.lastMsg.setText(chat.getLastMessage());
        
        // Format Time correctly (handles both raw timestamps and empty strings)
        String rawTime = chat.getTime();
        if (rawTime != null && !rawTime.isEmpty()) {
            try {
                long timestamp = Long.parseLong(rawTime);
                holder.time.setText(formatTime(timestamp));
            } catch (NumberFormatException e) {
                holder.time.setText(rawTime);
            }
        } else {
            holder.time.setText("");
        }

        holder.unreadIndicator.setVisibility(chat.hasUnread() ? View.VISIBLE : View.GONE);

        // Fix: Displaying Profile Picture with NO_WRAP for better compatibility
        if (chat.getProfilePictureUrl() != null && !chat.getProfilePictureUrl().isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(chat.getProfilePictureUrl(), Base64.NO_WRAP);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                if (decodedByte != null) {
                    holder.patientImage.setImageBitmap(decodedByte);
                    holder.patientImage.setPadding(0, 0, 0, 0); // Remove padding if image exists
                } else {
                    holder.patientImage.setImageResource(R.drawable.ic_profile);
                }
            } catch (Exception e) {
                holder.patientImage.setImageResource(R.drawable.ic_profile);
            }
        } else {
            holder.patientImage.setImageResource(R.drawable.ic_profile);
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), ChatActivity.class);
            intent.putExtra("otherUserId", chat.getOtherUserId());
            intent.putExtra("name", chat.getPatientName());
            v.getContext().startActivity(intent);
        });
    }

    private String formatTime(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, lastMsg, time;
        View unreadIndicator;
        ShapeableImageView patientImage;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.patientName);
            lastMsg = itemView.findViewById(R.id.lastMessage);
            time = itemView.findViewById(R.id.chatTime);
            unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
            patientImage = itemView.findViewById(R.id.patientImage);
        }
    }
}
