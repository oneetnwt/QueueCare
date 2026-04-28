package com.stratex.queuecare;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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

        setupDatePicker();
        setupTimePicker();

        confirmBtn.setOnClickListener(v -> {
            saveBooking();
        });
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
        
        if (date.isEmpty() || time.isEmpty() || service.isEmpty()) {
            Toast.makeText(getContext(), "Please fill in all details", Toast.LENGTH_SHORT).show();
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
        if (account == null) {
            Log.d("GoogleCalendar", "No Google account found for calendar sync");
            return;
        }

        new Thread(() -> {
            try {
                GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                        requireContext(), Collections.singleton(CalendarScopes.CALENDAR));
                credential.setSelectedAccount(account.getAccount());

                com.google.api.services.calendar.Calendar serviceClient = new com.google.api.services.calendar.Calendar.Builder(
                        new NetHttpTransport(),
                        new GsonFactory(),
                        credential)
                        .setApplicationName("QueueCare")
                        .build();

                Event event = new Event()
                        .setSummary("QueueCare Appointment: " + service)
                        .setDescription(notes.isEmpty() ? "No notes provided" : notes)
                        .setLocation("QueueCare Medical Clinic");

                String timeZone = java.util.TimeZone.getDefault().getID();
                DateTime startDateTime = new DateTime(calendar.getTime());
                EventDateTime start = new EventDateTime()
                        .setDateTime(startDateTime)
                        .setTimeZone(timeZone);
                event.setStart(start);

                // Add 30 minutes for duration
                Calendar endCalendar = (Calendar) calendar.clone();
                endCalendar.add(Calendar.MINUTE, 30);
                DateTime endDateTime = new DateTime(endCalendar.getTime());
                EventDateTime end = new EventDateTime()
                        .setDateTime(endDateTime)
                        .setTimeZone(timeZone);
                event.setEnd(end);

                serviceClient.events().insert("primary", event).execute();
                
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> 
                        Toast.makeText(getContext(), "Added to Google Calendar", Toast.LENGTH_SHORT).show()
                    );
                }
            } catch (Exception e) {
                Log.e("GoogleCalendar", "Error adding event", e);
            }
        }).start();
    }

    private void updateServiceSpinner(int dayOfWeek) {
        String service;
        switch (dayOfWeek) {
            case Calendar.MONDAY: service = "Consultation"; break;
            case Calendar.TUESDAY: service = "Prenatal"; break;
            case Calendar.WEDNESDAY: service = "Immunization"; break;
            case Calendar.THURSDAY: service = "Consultation"; break;
            case Calendar.FRIDAY: service = "Family Health Services"; break;
            default: service = ""; break;
        }

        if (service.isEmpty()) {
            serviceSpinner.setAdapter(null);
            Toast.makeText(getContext(), "Clinic is closed on the selected day", Toast.LENGTH_SHORT).show();
        } else {
            String[] services = {service};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, services);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            serviceSpinner.setAdapter(adapter);
        }
    }

    private void setupDatePicker() {
        dateInput.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
                    (view, year1, monthOfYear, dayOfMonth) -> {
                        Calendar tempCal = Calendar.getInstance();
                        tempCal.set(year1, monthOfYear, dayOfMonth);
                        int dayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK);

                        if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                            Toast.makeText(getContext(), "Please select a weekday (Monday-Friday)", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        selectedCalendar.set(Calendar.YEAR, year1);
                        selectedCalendar.set(Calendar.MONTH, monthOfYear);
                        selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        
                        String[] months = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
                        dateInput.setText(String.format(Locale.getDefault(), "%02d %s", dayOfMonth, months[monthOfYear]));
                        timeInput.setText(""); 
                        
                        updateServiceSpinner(dayOfWeek);
                    }, year, month, day);
            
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
            int hour = c.get(Calendar.HOUR_OF_DAY);
            int minute = c.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(requireContext(),
                    (view, hourOfDay, minute1) -> {
                        if (hourOfDay < 8 || hourOfDay >= 17) {
                            Toast.makeText(getContext(), "Please select a time between 8:00 AM and 5:00 PM", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        Calendar tempSelected = (Calendar) selectedCalendar.clone();
                        tempSelected.set(Calendar.HOUR_OF_DAY, hourOfDay);
                        tempSelected.set(Calendar.MINUTE, minute1);
                        tempSelected.set(Calendar.SECOND, 0);

                        if (tempSelected.before(Calendar.getInstance())) {
                            Toast.makeText(getContext(), "You cannot select a time in the past", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                        selectedCalendar.set(Calendar.MINUTE, minute1);

                        String ampm = (hourOfDay >= 12) ? "PM" : "AM";
                        int displayHour = (hourOfDay > 12) ? hourOfDay - 12 : (hourOfDay == 0 ? 12 : hourOfDay);
                        timeInput.setText(String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, minute1, ampm));
                    }, hour, minute, false);
            timePickerDialog.show();
        });
    }
}
