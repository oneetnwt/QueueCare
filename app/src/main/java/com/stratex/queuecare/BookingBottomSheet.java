package com.stratex.queuecare;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import android.util.Log;

public class BookingBottomSheet extends BottomSheetDialogFragment {

    private Spinner serviceSpinner;
    private EditText dateInput, timeInput, notesInput;
    private Button confirmBtn;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private Calendar selectedCalendar;

    @Override
    public int getTheme() {
        return R.style.BottomSheetDialogTheme;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(dialogInterface -> {
            BottomSheetDialog d = (BottomSheetDialog) dialogInterface;
            FrameLayout bottomSheet = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_booking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        selectedCalendar = Calendar.getInstance();

        serviceSpinner = view.findViewById(R.id.serviceSpinner);
        dateInput = view.findViewById(R.id.dateInput);
        timeInput = view.findViewById(R.id.timeInput);
        notesInput = view.findViewById(R.id.notesInput);
        confirmBtn = view.findViewById(R.id.confirmBookingBtn);

        // Initial state for spinner
        String[] initial = {"Select a date first"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, initial);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        serviceSpinner.setAdapter(adapter);
        serviceSpinner.setEnabled(false);

        setupDatePicker();
        setupTimePicker();

        confirmBtn.setOnClickListener(v -> saveBooking());
    }

    private void saveBooking() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(getContext(), "User not authenticated", Toast.LENGTH_SHORT).show();
            return;
        }

        String service = serviceSpinner.getSelectedItem() != null ? serviceSpinner.getSelectedItem().toString() : "";
        String date = dateInput.getText().toString();
        String time = timeInput.getText().toString();
        String notes = notesInput.getText().toString();
        
        if (date.isEmpty() || time.isEmpty() || service.equals("Select a date first") || service.isEmpty()) {
            Toast.makeText(getContext(), "Please select a valid date and time", Toast.LENGTH_SHORT).show();
            return;
        }

        Calendar now = Calendar.getInstance();
        if (selectedCalendar.before(now)) {
            Toast.makeText(getContext(), "Selected time is in the past", Toast.LENGTH_SHORT).show();
            return;
        }

        confirmBtn.setEnabled(false);
        confirmBtn.setText("Booking...");

        String appointmentId = mDatabase.child("appointments").push().getKey();
        
        Map<String, Object> appointmentData = new HashMap<>();
        appointmentData.put("id", appointmentId);
        appointmentData.put("userId", user.getUid());
        appointmentData.put("serviceName", service);
        appointmentData.put("date", date);
        appointmentData.put("time", time);
        appointmentData.put("status", "Upcoming");
        appointmentData.put("notes", notes);

        if (appointmentId != null) {
            mDatabase.child("appointments").child(appointmentId).setValue(appointmentData)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(getContext(), "Booking confirmed!", Toast.LENGTH_LONG).show();
                            addEventToGoogleCalendar(service, selectedCalendar, notes);
                            dismiss();
                        } else {
                            confirmBtn.setEnabled(true);
                            confirmBtn.setText("Confirm Booking");
                            Toast.makeText(getContext(), "Booking failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void addEventToGoogleCalendar(String service, Calendar calendar, String notes) {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(requireContext());
        if (account == null) return;

        new Thread(() -> {
            try {
                GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                        requireContext(), Collections.singleton(CalendarScopes.CALENDAR));
                credential.setSelectedAccount(account.getAccount());

                com.google.api.services.calendar.Calendar serviceClient = new com.google.api.services.calendar.Calendar.Builder(
                        new NetHttpTransport(), new GsonFactory(), credential)
                        .setApplicationName("QueueCare")
                        .build();

                Event event = new Event()
                        .setSummary("QueueCare: " + service)
                        .setDescription(notes)
                        .setLocation("QueueCare Medical Clinic");

                DateTime startDateTime = new DateTime(calendar.getTime());
                event.setStart(new EventDateTime().setDateTime(startDateTime).setTimeZone(java.util.TimeZone.getDefault().getID()));

                Calendar endCalendar = (Calendar) calendar.clone();
                endCalendar.add(Calendar.MINUTE, 30);
                event.setEnd(new EventDateTime().setDateTime(new DateTime(endCalendar.getTime())).setTimeZone(java.util.TimeZone.getDefault().getID()));

                serviceClient.events().insert("primary", event).execute();
            } catch (Exception e) {
                Log.e("GoogleCalendar", "Error", e);
            }
        }).start();
    }

    private void updateServiceSpinner(int dayOfWeek) {
        String service;
        switch (dayOfWeek) {
            case Calendar.MONDAY:
            case Calendar.THURSDAY: service = "Consultation"; break;
            case Calendar.TUESDAY: service = "Prenatal"; break;
            case Calendar.WEDNESDAY: service = "Immunization"; break;
            case Calendar.THURSDAY + 10: // This case is just for structure; handled by default if closed
            case Calendar.FRIDAY: service = "Family Health Services"; break;
            default: service = ""; break;
        }

        if (service.isEmpty()) {
            String[] closed = {"Clinic Closed"};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, closed);
            serviceSpinner.setAdapter(adapter);
            serviceSpinner.setEnabled(false);
            Toast.makeText(getContext(), "Clinic is closed on weekends", Toast.LENGTH_SHORT).show();
        } else {
            String[] services = {service};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, services);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            serviceSpinner.setAdapter(adapter);
            serviceSpinner.setEnabled(false); // Locked to the scheduled service
        }
    }

    private void setupDatePicker() {
        dateInput.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
                    (view, year, month, dayOfMonth) -> {
                        Calendar tempCal = Calendar.getInstance();
                        tempCal.set(year, month, dayOfMonth);
                        int dayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK);

                        if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                            Toast.makeText(getContext(), "Please select a weekday (Mon-Fri)", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        selectedCalendar.set(year, month, dayOfMonth);
                        String[] months = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
                        dateInput.setText(String.format(Locale.getDefault(), "%02d %s", dayOfMonth, months[month]));
                        timeInput.setText(""); 
                        updateServiceSpinner(dayOfWeek);
                    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            
            datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            datePickerDialog.show();
        });
    }

    private void setupTimePicker() {
        timeInput.setOnClickListener(v -> {
            if (dateInput.getText().toString().isEmpty()) {
                Toast.makeText(getContext(), "Please select a date first", Toast.LENGTH_SHORT).show();
                return;
            }

            final Calendar c = Calendar.getInstance();
            TimePickerDialog timePickerDialog = new TimePickerDialog(requireContext(),
                    (view, hourOfDay, minute) -> {
                        if (hourOfDay < 8 || hourOfDay >= 17) {
                            Toast.makeText(getContext(), "Clinic hours: 8:00 AM - 5:00 PM", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                        selectedCalendar.set(Calendar.MINUTE, minute);

                        String ampm = (hourOfDay >= 12) ? "PM" : "AM";
                        int displayHour = (hourOfDay > 12) ? hourOfDay - 12 : (hourOfDay == 0 ? 12 : hourOfDay);
                        timeInput.setText(String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, minute, ampm));
                    }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false);
            timePickerDialog.show();
        });
    }
}
