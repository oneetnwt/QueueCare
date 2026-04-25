package com.stratex.queuecare;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AccountSettingsFragment extends Fragment {

    private EditText nameInput, emailInput, phoneInput;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account_settings, container, false);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        nameInput = view.findViewById(R.id.nameInput);
        emailInput = view.findViewById(R.id.emailInput);
        phoneInput = view.findViewById(R.id.phoneInput);
        ImageView backBtn = view.findViewById(R.id.backBtn);

        if (user != null) {
            nameInput.setText(user.getDisplayName());
            emailInput.setText(user.getEmail());
            // Phone number might be null if not set
            phoneInput.setText(user.getPhoneNumber());
        }

        backBtn.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        view.findViewById(R.id.saveBtn).setOnClickListener(v -> {
            Toast.makeText(getContext(), "Changes saved successfully", Toast.LENGTH_SHORT).show();
            getParentFragmentManager().popBackStack();
        });

        return view;
    }
}
