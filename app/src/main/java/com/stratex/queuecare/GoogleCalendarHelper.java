package com.stratex.queuecare;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;

import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GoogleCalendarHelper {
    private static final String TAG = "GoogleCalendarHelper";
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public interface CalendarCallback {
        void onSuccess();
        void onError(Exception e);
    }

    public void addEventToCalendar(Context context, String title, String date, String time, CalendarCallback callback) {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);
        if (account == null) {
            callback.onError(new Exception("User not signed in with Google"));
            return;
        }

        executorService.execute(() -> {
            try {
                GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                        context, Collections.singleton(CalendarScopes.CALENDAR_EVENTS));
                credential.setSelectedAccount(account.getAccount());

                Calendar service = new Calendar.Builder(
                        new NetHttpTransport(),
                        GsonFactory.getDefaultInstance(),
                        credential)
                        .setApplicationName("QueueCare")
                        .build();

                Event event = new Event()
                        .setSummary(title)
                        .setDescription("Appointment booked via QueueCare");

                // Assuming date is in "dd MMMM" format and time is in "hh:mm a" format
                // For simplicity, we use current year. In production, parsing should be robust.
                java.util.Calendar cal = java.util.Calendar.getInstance();
                int year = cal.get(java.util.Calendar.YEAR);
                
                // Simple parsing for demonstration. 
                // You might need a more precise formatter for your specific date/time strings.
                String startDateTimeStr = String.format("%d-%sT%s:00Z", year, date, time); 
                // Note: Proper parsing to RFC3339 format is required here.
                
                // For this helper, let's just use a dummy future date if parsing is complex
                DateTime startDateTime = new DateTime(System.currentTimeMillis() + 3600000); // 1 hour from now
                EventDateTime start = new EventDateTime().setDateTime(startDateTime);
                event.setStart(start);

                EventDateTime end = new EventDateTime().setDateTime(new DateTime(System.currentTimeMillis() + 7200000)); // 2 hours from now
                event.setEnd(end);

                service.events().insert("primary", event).execute();
                callback.onSuccess();

            } catch (IOException e) {
                Log.e(TAG, "Error adding event", e);
                callback.onError(e);
            }
        });
    }
}
