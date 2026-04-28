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
import com.facebook.shimmer.ShimmerFrameLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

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
        
        holder.showActualContent();

        holder.serviceName.setText(appointment.getServiceName());
        holder.appointmentTime.setText(appointment.getTime());
        holder.status.setText(appointment.getStatus());
        
        // Handle Date and Day of Week
        String dateStr = appointment.getDate();
        if (dateStr != null && !dateStr.isEmpty()) {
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

        // Handle Patient Name
        if (appointment.getPatientName() != null && !appointment.getPatientName().isEmpty()) {
            holder.patientName.setText(appointment.getPatientName());
        } else {
            holder.patientName.setText("...");
            if (appointment.getUserId() != null) {
                DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(appointment.getUserId());
                userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String firstName = snapshot.child("firstName").getValue(String.class);
                            String lastName = snapshot.child("lastName").getValue(String.class);
                            String fullName = (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
                            String finalName = fullName.trim().isEmpty() ? "Patient" : fullName;
                            holder.patientName.setText(finalName);
                            appointment.setPatientName(finalName);
                        } else {
                            holder.patientName.setText("User");
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
            }
        }

        if ("Done".equalsIgnoreCase(appointment.getStatus()) || "Completed".equalsIgnoreCase(appointment.getStatus())) {
            holder.status.setTextColor(Color.parseColor("#27AE60"));
            holder.itemView.setAlpha(0.7f);
        } else {
            holder.status.setTextColor(Color.parseColor("#CC5500"));
            holder.itemView.setAlpha(1.0f);
        }

        if (User.ROLE_MEDICAL_WORKER.equalsIgnoreCase(userRole) || "health_worker".equalsIgnoreCase(userRole)) {
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
        } else {
            holder.itemView.setOnClickListener(v -> {
                if ("Done".equalsIgnoreCase(appointment.getStatus()) || "Completed".equalsIgnoreCase(appointment.getStatus())) {
                    Toast.makeText(v.getContext(), "This appointment has already been completed.", Toast.LENGTH_SHORT).show();
                } else {
                    if (isToday(appointment.getDate())) {
                        showQRCodeDialog(v.getContext(), appointment);
                    } else {
                        Toast.makeText(v.getContext(), "QR Code is only available on the day of appointment (" + appointment.getDate() + ")", Toast.LENGTH_LONG).show();
                    }
                }
            });
        }
    }

    private boolean isToday(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM", Locale.getDefault());
            Date apptDate = sdf.parse(dateStr);
            if (apptDate == null) return false;
            Calendar apptCal = Calendar.getInstance();
            apptCal.setTime(apptDate);
            Calendar today = Calendar.getInstance();
            return apptCal.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH) &&
                   apptCal.get(Calendar.MONTH) == today.get(Calendar.MONTH);
        } catch (Exception e) {
            return false;
        }
    }

    private void showQRCodeDialog(android.content.Context context, Appointment appointment) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_qr_code, null);
        ImageView qrCodeImage = dialogView.findViewById(R.id.qrCodeImage);
        TextView serviceNameText = dialogView.findViewById(R.id.serviceNameText);
        serviceNameText.setText(appointment.getServiceName());
        try {
            qrCodeImage.setImageBitmap(generateQRCode(appointment.getId()));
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
                            Toast.makeText(context, "Appointment verified and completed!", Toast.LENGTH_LONG).show();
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
        int width = bitMatrix.getWidth(), height = bitMatrix.getHeight();
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                bitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
            }
        }
        return bitmap;
    }

    @Override
    public int getItemCount() { return appointments.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView patientName, serviceName, appointmentDay, appointmentMonth, appointmentDayName, appointmentTime, status;
        View dateBox, timeLayout, arrowIcon;
        View skeletonDateBox, skeletonName, skeletonService;
        ShimmerFrameLayout shimmerView;

        ViewHolder(View itemView) {
            super(itemView);
            shimmerView = itemView.findViewById(R.id.shimmerView);
            dateBox = itemView.findViewById(R.id.dateBox);
            patientName = itemView.findViewById(R.id.patientName);
            serviceName = itemView.findViewById(R.id.serviceName);
            appointmentDay = itemView.findViewById(R.id.appointmentDay);
            appointmentMonth = itemView.findViewById(R.id.appointmentMonth);
            appointmentDayName = itemView.findViewById(R.id.appointmentDayName);
            timeLayout = itemView.findViewById(R.id.timeLayout);
            appointmentTime = itemView.findViewById(R.id.appointmentTime);
            status = itemView.findViewById(R.id.appointmentStatus);
            arrowIcon = itemView.findViewById(R.id.arrowIcon);
            skeletonDateBox = itemView.findViewById(R.id.skeletonDateBox);
            skeletonName = itemView.findViewById(R.id.skeletonName);
            skeletonService = itemView.findViewById(R.id.skeletonService);
        }

        void showActualContent() {
            if (shimmerView != null) {
                shimmerView.stopShimmer();
                shimmerView.setShimmer(null);
            }
            if (skeletonDateBox != null) skeletonDateBox.setVisibility(View.GONE);
            if (skeletonName != null) skeletonName.setVisibility(View.GONE);
            if (skeletonService != null) skeletonService.setVisibility(View.GONE);
            
            if (dateBox != null) dateBox.setVisibility(View.VISIBLE);
            if (patientName != null) patientName.setVisibility(View.VISIBLE);
            if (serviceName != null) serviceName.setVisibility(View.VISIBLE);
            if (timeLayout != null) timeLayout.setVisibility(View.VISIBLE);
            if (status != null) status.setVisibility(View.VISIBLE);
            if (arrowIcon != null) arrowIcon.setVisibility(View.VISIBLE);
        }
    }
}
