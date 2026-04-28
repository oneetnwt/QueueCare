package com.stratex.queuecare;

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
import com.stratex.queuecare.models.Appointment;
import com.facebook.shimmer.ShimmerFrameLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.ViewHolder> {

    private List<Appointment> appointmentList;

    public AppointmentAdapter(List<Appointment> appointmentList) {
        this.appointmentList = appointmentList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_appointment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Appointment appointment = appointmentList.get(position);
        
        // Hide skeleton and show actual content immediately
        holder.showActualContent();

        holder.serviceName.setText(appointment.getServiceName());
        holder.patientName.setText(appointment.getPatientName() != null ? appointment.getPatientName() : "Patient");
        
        // Handle Date and Day of Week
        String dateStr = appointment.getDate();
        if (dateStr != null) {
            String[] dateParts = dateStr.split(" ");
            if (dateParts.length >= 2) {
                holder.appointmentDay.setText(dateParts[0]);
                holder.appointmentMonth.setText(dateParts[1].substring(0, Math.min(3, dateParts[1].length())));
                
                // Set Day of Week (MON, TUE, etc.)
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM", Locale.getDefault());
                    Date date = sdf.parse(dateStr);
                    if (date != null) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTime(date);
                        SimpleDateFormat daySdf = new SimpleDateFormat("EEE", Locale.getDefault());
                        holder.appointmentDayName.setText(daySdf.format(date).toUpperCase());
                    }
                } catch (ParseException e) {
                    holder.appointmentDayName.setText("");
                }
            } else {
                holder.appointmentDay.setText(dateStr);
                holder.appointmentMonth.setText("");
                holder.appointmentDayName.setText("");
            }
        }
        
        holder.appointmentTime.setText(appointment.getTime());
        holder.appointmentStatus.setText(appointment.getStatus());

        // Visual feedback for completed appointments
        if ("Done".equalsIgnoreCase(appointment.getStatus()) || "Completed".equalsIgnoreCase(appointment.getStatus())) {
            holder.appointmentStatus.setTextColor(Color.parseColor("#27AE60")); // success_green
            holder.itemView.setAlpha(0.6f);
        } else {
            holder.appointmentStatus.setTextColor(Color.parseColor("#CC5500")); // primary_orange
            holder.itemView.setAlpha(1.0f);
        }

        holder.itemView.setOnClickListener(v -> {
            if ("Done".equalsIgnoreCase(appointment.getStatus()) || "Completed".equalsIgnoreCase(appointment.getStatus())) {
                Toast.makeText(v.getContext(), "Your appointment has been completed.", Toast.LENGTH_SHORT).show();
            } else {
                showQRCodeDialog(v.getContext(), appointment);
            }
        });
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
        
        if (appointment.getId() != null) {
            DatabaseReference statusRef = FirebaseDatabase.getInstance().getReference("appointments")
                    .child(appointment.getId()).child("status");
            
            ValueEventListener statusListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String status = snapshot.getValue(String.class);
                    if ("Done".equalsIgnoreCase(status) || "Completed".equalsIgnoreCase(status)) {
                        if (dialog.isShowing()) {
                            dialog.dismiss();
                            Toast.makeText(context, "Appointment Completed Successfully!", Toast.LENGTH_LONG).show();
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            };
            
            statusRef.addValueEventListener(statusListener);
            dialog.setOnDismissListener(d -> statusRef.removeEventListener(statusListener));
        }
        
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
        return appointmentList.size();
    }

    public void updateData(List<Appointment> newList) {
        this.appointmentList = newList;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView patientName, serviceName, appointmentDay, appointmentMonth, appointmentDayName, appointmentTime, appointmentStatus;
        View dateBox, timeLayout, arrowIcon;
        View skeletonDateBox, skeletonName, skeletonService;
        ShimmerFrameLayout shimmerView;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            shimmerView = itemView.findViewById(R.id.shimmerView);
            
            // Actual Content
            dateBox = itemView.findViewById(R.id.dateBox);
            patientName = itemView.findViewById(R.id.patientName);
            serviceName = itemView.findViewById(R.id.serviceName);
            appointmentDay = itemView.findViewById(R.id.appointmentDay);
            appointmentMonth = itemView.findViewById(R.id.appointmentMonth);
            appointmentDayName = itemView.findViewById(R.id.appointmentDayName);
            appointmentTime = itemView.findViewById(R.id.appointmentTime);
            appointmentStatus = itemView.findViewById(R.id.appointmentStatus);
            timeLayout = itemView.findViewById(R.id.timeLayout);
            arrowIcon = itemView.findViewById(R.id.arrowIcon);

            // Skeletons
            skeletonDateBox = itemView.findViewById(R.id.skeletonDateBox);
            skeletonName = itemView.findViewById(R.id.skeletonName);
            skeletonService = itemView.findViewById(R.id.skeletonService);
        }

        void showActualContent() {
            if (shimmerView != null) {
                shimmerView.stopShimmer();
                shimmerView.setShimmer(null);
            }
            
            // Hide skeletons
            if (skeletonDateBox != null) skeletonDateBox.setVisibility(View.GONE);
            if (skeletonName != null) skeletonName.setVisibility(View.GONE);
            if (skeletonService != null) skeletonService.setVisibility(View.GONE);
            
            // Show content
            if (dateBox != null) dateBox.setVisibility(View.VISIBLE);
            if (patientName != null) patientName.setVisibility(View.VISIBLE);
            if (serviceName != null) serviceName.setVisibility(View.VISIBLE);
            if (timeLayout != null) timeLayout.setVisibility(View.VISIBLE);
            if (appointmentStatus != null) appointmentStatus.setVisibility(View.VISIBLE);
            if (arrowIcon != null) arrowIcon.setVisibility(View.VISIBLE);
        }
    }
}
