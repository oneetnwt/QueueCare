package com.stratex.queuecare.adapters;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.stratex.queuecare.R;
import com.stratex.queuecare.models.Appointment;
import com.stratex.queuecare.models.User;

import java.util.List;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.ViewHolder> {

    private List<Appointment> appointments;
    private String userRole = User.ROLE_USER;

    public AppointmentAdapter(List<Appointment> appointments) {
        this.appointments = appointments;
    }

    public void updateData(List<Appointment> appointments) {
        this.appointments = appointments;
        notifyDataSetChanged();
    }

    public void setUserRole(String role) {
        this.userRole = role;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_appointment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Appointment appointment = appointments.get(position);
        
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
                        // Cache it in the model for when scrolling back
                        appointment.setPatientName(fullName);
                    } else {
                        holder.patientName.setText("Unknown Patient");
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    holder.patientName.setText("Error Loading");
                }
            });
        } else {
            holder.patientName.setText(appointment.getPatientName() != null ? appointment.getPatientName() : "No Name");
        }

        holder.serviceName.setText(appointment.getServiceName());
        
        // Split date (e.g., "22 April" -> "22", "Apr")
        String dateStr = appointment.getDate();
        if (dateStr != null && !dateStr.isEmpty()) {
            String[] dateParts = dateStr.split(" ");
            if (dateParts.length >= 2) {
                holder.appointmentDay.setText(dateParts[0]);
                holder.appointmentMonth.setText(dateParts[1].substring(0, Math.min(3, dateParts[1].length())));
            } else {
                holder.appointmentDay.setText(dateStr);
                holder.appointmentMonth.setText("");
            }
        }
        
        holder.appointmentTime.setText(appointment.getTime());
        holder.status.setText(appointment.getStatus());

        // Update UI based on status
        if ("Done".equalsIgnoreCase(appointment.getStatus()) || "Completed".equalsIgnoreCase(appointment.getStatus())) {
            holder.status.setTextColor(Color.parseColor("#27AE60")); // success_green
            holder.itemView.setAlpha(0.7f);
        } else {
            holder.status.setTextColor(Color.parseColor("#CC5500")); // primary_orange
            holder.itemView.setAlpha(1.0f);
        }

        // Only set click listener if the user is not a medical worker
        if (User.ROLE_MEDICAL_WORKER.equalsIgnoreCase(userRole) || "health_worker".equalsIgnoreCase(userRole)) {
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
            holder.itemView.setFocusable(false);
        } else {
            holder.itemView.setClickable(true);
            holder.itemView.setFocusable(true);
            holder.itemView.setOnClickListener(v -> {
                // Patients see QR codes for active appointments
                if ("Done".equalsIgnoreCase(appointment.getStatus()) || "Completed".equalsIgnoreCase(appointment.getStatus())) {
                    Toast.makeText(v.getContext(), "This appointment has already been completed.", Toast.LENGTH_SHORT).show();
                } else if ("Upcoming".equalsIgnoreCase(appointment.getStatus()) || "Waiting".equalsIgnoreCase(appointment.getStatus())) {
                    showQRCodeDialog(v.getContext(), appointment);
                }
            });
        }
    }

    private void showQRCodeDialog(android.content.Context context, Appointment appointment) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_qr_code, null);
        ImageView qrCodeImage = dialogView.findViewById(R.id.qrCodeImage);
        TextView serviceNameText = dialogView.findViewById(R.id.serviceNameText);
        
        serviceNameText.setText(appointment.getServiceName());
        
        try {
            Bitmap bitmap = generateQRCode(appointment.getId());
            qrCodeImage.setImageBitmap(bitmap);
        } catch (WriterException e) {
            e.printStackTrace();
        }
        
        builder.setView(dialogView);
        builder.setPositiveButton("Close", null);
        
        AlertDialog dialog = builder.create();

        DatabaseReference appointmentRef = FirebaseDatabase.getInstance().getReference("appointments")
                .child(appointment.getId()).child("status");
        
        ValueEventListener statusListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String status = snapshot.getValue(String.class);
                if ("Done".equalsIgnoreCase(status) || "Completed".equalsIgnoreCase(status)) {
                    if (dialog.isShowing()) {
                        dialog.dismiss();
                        Toast.makeText(context, "Appointment verified and completed!", Toast.LENGTH_LONG).show();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        appointmentRef.addValueEventListener(statusListener);
        dialog.setOnDismissListener(d -> appointmentRef.removeEventListener(statusListener));

        dialog.show();
    }

    private Bitmap generateQRCode(String text) throws WriterException {
        if (text == null) text = "empty";
        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, 512, 512);
        int width = bitMatrix.getWidth();
        int height = bitMatrix.getHeight();
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                bitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
            }
        }
        return bitmap;
    }

    @Override
    public int getItemCount() {
        return appointments.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView patientName, serviceName, appointmentDay, appointmentMonth, appointmentTime, status;

        ViewHolder(View itemView) {
            super(itemView);
            patientName = itemView.findViewById(R.id.patientName);
            serviceName = itemView.findViewById(R.id.serviceName);
            appointmentDay = itemView.findViewById(R.id.appointmentDay);
            appointmentMonth = itemView.findViewById(R.id.appointmentMonth);
            appointmentTime = itemView.findViewById(R.id.appointmentTime);
            status = itemView.findViewById(R.id.appointmentStatus);
        }
    }
}
