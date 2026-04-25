package com.stratex.queuecare;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.stratex.queuecare.models.Appointment;

import java.util.ArrayList;
import java.util.List;

public class HistoryFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        RecyclerView recyclerView = view.findViewById(R.id.historyRecyclerView);
        ImageView backBtn = view.findViewById(R.id.backBtn);

        backBtn.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        List<Appointment> historyList = new ArrayList<>();
        historyList.add(new Appointment("General Consultation", "10 March", "11:00 AM", "Completed"));
        historyList.add(new Appointment("Eye Examination", "25 Feb", "02:30 PM", "Completed"));
        historyList.add(new Appointment("Vaccination", "15 Jan", "09:00 AM", "Completed"));
        historyList.add(new Appointment("Dental Checkup", "12 Dec", "04:00 PM", "Completed"));

        AppointmentAdapter adapter = new AppointmentAdapter(historyList);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        return view;
    }
}
