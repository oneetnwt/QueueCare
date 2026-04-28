package com.stratex.queuecare;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.auth.LoginActivity;
import com.stratex.queuecare.models.User;

public class ProfileFragment extends Fragment {

    private TextView profileName, profileEmail, statVisits, statGender;
    private ImageView profileImage;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private LinearLayout accountSettingsBtn, logoutBtn, manageAnnouncementsBtn;
    private View announcementDivider;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        FirebaseUser user = mAuth.getCurrentUser();

        profileName = view.findViewById(R.id.profileName);
        profileEmail = view.findViewById(R.id.profileEmail);
        profileImage = view.findViewById(R.id.profileImage);
        statVisits = view.findViewById(R.id.statVisits);
        statGender = view.findViewById(R.id.statGender);

        accountSettingsBtn = view.findViewById(R.id.accountSettingsBtn);
        logoutBtn = view.findViewById(R.id.logoutBtn);
        manageAnnouncementsBtn = view.findViewById(R.id.manageAnnouncementsBtn);
        announcementDivider = view.findViewById(R.id.announcementDivider);

        if (user != null) {
            profileEmail.setText(user.getEmail());
            fetchUserData(user.getUid());
            fetchAppointmentStats(user.getUid());
        }

        // Back Button
        view.findViewById(R.id.backBtn).setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            } else {
                View profileContainer = getActivity().findViewById(R.id.profile_container);
                if (profileContainer != null) profileContainer.setVisibility(View.GONE);
            }
        });

        // Account Overview Buttons
        accountSettingsBtn.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), EditProfileActivity.class);
            startActivity(intent);
        });

        manageAnnouncementsBtn.setOnClickListener(v -> {
            getParentFragmentManager().beginTransaction()
                    .setCustomAnimations(R.anim.slide_in_right, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_right)
                    .replace(getId(), new WorkerAnnouncementsFragment())
                    .addToBackStack(null)
                    .commit();
        });

        logoutBtn.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        return view;
    }

    private void fetchUserData(String uid) {
        mDatabase.child("users").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null && isAdded()) {
                    profileName.setText(user.getFirstName() + " " + user.getLastName());
                    statGender.setText(user.getGender() != null ? user.getGender() : "N/A");
                    
                    // Show management button only for medical workers
                    if (User.ROLE_MEDICAL_WORKER.equals(user.getRole())) {
                        manageAnnouncementsBtn.setVisibility(View.VISIBLE);
                        announcementDivider.setVisibility(View.VISIBLE);
                    } else {
                        manageAnnouncementsBtn.setVisibility(View.GONE);
                        announcementDivider.setVisibility(View.GONE);
                    }

                    if (user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isEmpty()) {
                        try {
                            byte[] decodedString = Base64.decode(user.getProfilePictureUrl(), Base64.DEFAULT);
                            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                            profileImage.setImageBitmap(decodedByte);
                        } catch (Exception e) {
                            profileImage.setImageResource(R.drawable.ic_profile);
                        }
                    } else {
                        profileImage.setImageResource(R.drawable.ic_profile);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void fetchAppointmentStats(String uid) {
        mDatabase.child("appointments").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int visits = 0;
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    String apptUserId = postSnapshot.child("userId").getValue(String.class);
                    String status = postSnapshot.child("status").getValue(String.class);
                    if (uid.equals(apptUserId) && "Completed".equalsIgnoreCase(status)) {
                        visits++;
                    }
                }
                statVisits.setText(String.valueOf(visits));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() != null) {
            BottomNavigationView nav = getActivity().findViewById(R.id.bottomNavigation);
            View fab = getActivity().findViewById(R.id.fab_book);
            if (nav != null) nav.setVisibility(View.GONE);
            if (fab != null) fab.setVisibility(View.GONE);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        if (getActivity() != null) {
            BottomNavigationView nav = getActivity().findViewById(R.id.bottomNavigation);
            View fab = getActivity().findViewById(R.id.fab_book);
            if (nav != null) nav.setVisibility(View.VISIBLE);
            if (fab != null) fab.setVisibility(View.VISIBLE);
        }
    }
}
