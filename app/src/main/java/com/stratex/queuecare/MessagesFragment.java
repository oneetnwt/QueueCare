package com.stratex.queuecare;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.stratex.queuecare.models.User;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.stratex.queuecare.adapters.MedicalWorkerHorizontalAdapter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MessagesFragment extends Fragment {

    private static final String TAG = "MessagesFragment";
    private RecyclerView recyclerView; // Recent chats
    private RecyclerView workersRecyclerView; // Medical staff horizontal
    private ShimmerFrameLayout skeletonWorkers, skeletonMessages;
    private PatientChatAdapter adapter;
    private MedicalWorkerHorizontalAdapter workersAdapter;
    private List<PatientChat> chatList;
    private List<PatientChat> workersList;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private ImageView profileImage;
    private LinearLayout noDataLayout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_messages, container, false);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        FirebaseUser user = mAuth.getCurrentUser();

        recyclerView = view.findViewById(R.id.messagesRecyclerView);
        workersRecyclerView = view.findViewById(R.id.workersRecyclerView);
        skeletonWorkers = view.findViewById(R.id.skeletonWorkers);
        skeletonMessages = view.findViewById(R.id.skeletonMessages);
        profileImage = view.findViewById(R.id.profileImageSmall);
        noDataLayout = view.findViewById(R.id.noDataLayout);

        chatList = new ArrayList<>();
        adapter = new PatientChatAdapter(chatList);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        workersList = new ArrayList<>();
        workersAdapter = new MedicalWorkerHorizontalAdapter(workersList);
        workersRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        workersRecyclerView.setAdapter(workersAdapter);

        if (user != null) {
            fetchUserData(user.getUid());
            fetchMedicalStaff(user.getUid()); // Pass current user ID to exclude
            
            // Fetch recent chats regardless of role
            setupRecentChats(user.getUid());
        }

        profileImage.setOnClickListener(v -> {
            View profileContainer = getActivity().findViewById(R.id.profile_container);
            if (profileContainer != null) {
                profileContainer.setVisibility(View.VISIBLE);
                getParentFragmentManager().beginTransaction()
                        .setCustomAnimations(R.anim.slide_in_right, 0, 0, R.anim.slide_out_right)
                        .replace(R.id.profile_container, new ProfileFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });

        return view;
    }

    private void fetchMedicalStaff(String currentUserId) {
        mDatabase.child("users").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                workersList.clear();
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    String workerUid = postSnapshot.getKey();
                    
                    // Skip if this is the current user
                    if (workerUid != null && workerUid.equals(currentUserId)) {
                        continue;
                    }

                    String role = postSnapshot.child("role").getValue(String.class);
                    
                    if (role != null && (role.equalsIgnoreCase("medical_worker") || role.equalsIgnoreCase("health_worker"))) {
                        String fName = postSnapshot.child("firstName").getValue(String.class);
                        String lName = postSnapshot.child("lastName").getValue(String.class);
                        String pPic = postSnapshot.child("profilePictureUrl").getValue(String.class);
                        
                        PatientChat worker = new PatientChat();
                        worker.setOtherUserId(workerUid);
                        worker.setPatientName((fName != null ? fName : "") + " " + (lName != null ? lName : ""));
                        worker.setProfilePictureUrl(pPic);
                        workersList.add(worker);
                    }
                }
                workersAdapter.notifyDataSetChanged();
                skeletonWorkers.stopShimmer();
                skeletonWorkers.setVisibility(View.GONE);
                workersRecyclerView.setVisibility(View.VISIBLE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Database error: " + error.getMessage());
                if (isAdded()) {
                    skeletonWorkers.stopShimmer();
                    skeletonWorkers.setVisibility(View.GONE);
                }
            }
        });
    }

    private String getTodayService() {
        Calendar calendar = Calendar.getInstance();
        int day = calendar.get(Calendar.DAY_OF_WEEK);
        switch (day) {
            case Calendar.MONDAY: return "Today: Consultation";
            case Calendar.TUESDAY: return "Today: Prenatal";
            case Calendar.WEDNESDAY: return "Today: Immunization";
            case Calendar.THURSDAY: return "Today: Consultation";
            case Calendar.FRIDAY: return "Today: Family Health Services";
            default: return "Clinic Closed today";
        }
    }

    private void setupRecentChats(String userId) {
        mDatabase.child("chats").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                
                chatList.clear();
                for (DataSnapshot chatSnapshot : snapshot.getChildren()) {
                    String participant1 = chatSnapshot.child("user1").getValue(String.class);
                    String participant2 = chatSnapshot.child("user2").getValue(String.class);

                    if (userId.equals(participant1) || userId.equals(participant2)) {
                        PatientChat chat = new PatientChat();
                        chat.setChatId(chatSnapshot.getKey());
                        chat.setLastMessage(chatSnapshot.child("lastMessage").getValue(String.class));
                        chat.setTime(chatSnapshot.child("lastMessageTime").getValue(String.class));
                        
                        String otherUid = userId.equals(participant1) ? participant2 : participant1;
                        chat.setOtherUserId(otherUid);
                        
                        fetchOtherUserInfo(otherUid, chat);
                        chatList.add(chat);
                    }
                }
                if (chatList.isEmpty()) {
                    skeletonMessages.stopShimmer();
                    skeletonMessages.setVisibility(View.GONE);
                    updateUI();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) {
                    skeletonMessages.stopShimmer();
                    skeletonMessages.setVisibility(View.GONE);
                    updateUI();
                }
            }
        });
    }

    private void updateUI() {
        if (!isAdded()) return;
        if (chatList.isEmpty()) {
            noDataLayout.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            noDataLayout.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter.notifyDataSetChanged();
        }
    }

    private void fetchOtherUserInfo(String otherUid, PatientChat chat) {
        mDatabase.child("users").child(otherUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                String fName = snapshot.child("firstName").getValue(String.class);
                String lName = snapshot.child("lastName").getValue(String.class);
                String pPic = snapshot.child("profilePictureUrl").getValue(String.class);
                
                chat.setPatientName((fName != null ? fName : "") + " " + (lName != null ? lName : ""));
                chat.setProfilePictureUrl(pPic);
                
                // Only hide skeleton when all visible items are fetched or at least some data is ready
                skeletonMessages.stopShimmer();
                skeletonMessages.setVisibility(View.GONE);
                updateUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) {
                    skeletonMessages.stopShimmer();
                    skeletonMessages.setVisibility(View.GONE);
                    updateUI();
                }
            }
        });
    }

    private void fetchUserData(String uid) {
        mDatabase.child("users").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                String pPic = snapshot.child("profilePictureUrl").getValue(String.class);
                if (pPic != null && !pPic.isEmpty()) {
                    try {
                        byte[] decodedString = Base64.decode(pPic, Base64.NO_WRAP);
                        Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        profileImage.setImageBitmap(decodedByte);
                    } catch (Exception e) {
                        profileImage.setImageResource(R.drawable.ic_profile);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
