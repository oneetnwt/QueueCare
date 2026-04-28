package com.stratex.queuecare;

import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import com.google.firebase.database.ChildEventListener;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import android.view.View;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import com.stratex.queuecare.models.User;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

public class ChatActivity extends AppCompatActivity {

    private static final String TAG = "ChatActivity";

    private RecyclerView chatRecyclerView;
    private EditText messageInput;
    private MaterialButton sendBtn;
    private ImageView backBtn, attachBtn;
    private ShapeableImageView chatProfileImage;
    private View onlineIndicator;
    private TextView chatNameText, chatStatusText;
    private ChatAdapter chatAdapter;
    private List<ChatMessage> messageList;

    private String currentUserId;
    private String otherUserId;
    private String chatRoomId;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        otherUserId = getIntent().getStringExtra("otherUserId");
        String otherUserName = getIntent().getStringExtra("name");

        currentUserId = FirebaseAuth.getInstance().getUid();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        if (currentUserId == null || otherUserId == null) {
            Toast.makeText(this, "Error initializing chat", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Unique chat room ID for two users
        chatRoomId = currentUserId.compareTo(otherUserId) < 0 
                ? currentUserId + "_" + otherUserId 
                : otherUserId + "_" + currentUserId;

        chatNameText = findViewById(R.id.chatNameText);
        chatStatusText = findViewById(R.id.chatStatusText);
        chatProfileImage = findViewById(R.id.chatProfileImage);
        onlineIndicator = findViewById(R.id.onlineIndicator);
        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        messageInput = findViewById(R.id.messageInput);
        sendBtn = findViewById(R.id.sendBtn);
        backBtn = findViewById(R.id.backBtn);
        attachBtn = findViewById(R.id.attachBtn);

        if (otherUserName != null) {
            chatNameText.setText(otherUserName);
        }

        loadOtherUserInfo();

        messageList = new ArrayList<>();
        chatAdapter = new ChatAdapter(messageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        chatRecyclerView.setLayoutManager(layoutManager);
        chatRecyclerView.setAdapter(chatAdapter);

        // Scroll to bottom when keyboard appears
        chatRecyclerView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (bottom < oldBottom) {
                chatRecyclerView.postDelayed(() -> {
                    if (chatAdapter.getItemCount() > 0) {
                        chatRecyclerView.smoothScrollToPosition(chatAdapter.getItemCount() - 1);
                    }
                }, 100);
            }
        });

        backBtn.setOnClickListener(v -> finish());
        sendBtn.setOnClickListener(v -> sendMessage());
        attachBtn.setOnClickListener(v -> Toast.makeText(this, "Attachment feature coming soon", Toast.LENGTH_SHORT).show());

        listenForMessages();
    }

    private void loadOtherUserInfo() {
        mDatabase.child("users").child(otherUserId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    chatNameText.setText(user.getFirstName() + " " + user.getLastName());
                    
                    // Check for profilePicture or profilePictureUrl
                    String imageUrl = user.getProfilePictureUrl();
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        imageUrl = snapshot.child("profilePicture").getValue(String.class);
                    }

                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        // Try decoding as Base64 first (like PatientChatAdapter)
                        try {
                            byte[] decodedString = Base64.decode(imageUrl, Base64.NO_WRAP);
                            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                            if (decodedByte != null) {
                                chatProfileImage.setImageBitmap(decodedByte);
                                chatProfileImage.setPadding(0, 0, 0, 0);
                            } else {
                                loadWithGlide(imageUrl);
                            }
                        } catch (Exception e) {
                            loadWithGlide(imageUrl);
                        }
                    } else {
                        chatProfileImage.setImageResource(R.drawable.ic_profile);
                    }

                    // For status, usually we have a separate node or field. 
                    // Assuming 'status' field exists in DB for this demo.
                    String status = snapshot.child("status").getValue(String.class);
                    if ("online".equalsIgnoreCase(status)) {
                        chatStatusText.setText("Online");
                        chatStatusText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                        onlineIndicator.setVisibility(View.VISIBLE);
                    } else {
                        chatStatusText.setText("Offline");
                        chatStatusText.setTextColor(getResources().getColor(android.R.color.darker_gray));
                        onlineIndicator.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error loading user info: " + error.getMessage());
            }
        });
    }

    private void loadWithGlide(String url) {
        Glide.with(ChatActivity.this)
                .load(url)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .circleCrop()
                .into(chatProfileImage);
    }

    private void listenForMessages() {
        mDatabase.child("chats").child(chatRoomId).child("messages")
                .addChildEventListener(new ChildEventListener() {
                    @Override
                    public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                        ChatMessage message = snapshot.getValue(ChatMessage.class);
                        if (message != null) {
                            messageList.add(message);
                            int position = messageList.size() - 1;
                            chatAdapter.notifyItemInserted(position);
                            
                            // Smooth scroll to new message
                            chatRecyclerView.post(() -> {
                                chatRecyclerView.smoothScrollToPosition(position);
                            });
                        }
                    }

                    @Override
                    public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}

                    @Override
                    public void onChildRemoved(@NonNull DataSnapshot snapshot) {}

                    @Override
                    public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Database error: " + error.getMessage());
                    }
                });
    }

    private void sendMessage() {
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;

        long timestamp = System.currentTimeMillis();
        ChatMessage message = new ChatMessage(text, currentUserId, timestamp);

        // Save message to chat room
        mDatabase.child("chats").child(chatRoomId).child("messages").push().setValue(message)
                .addOnSuccessListener(aVoid -> {
                    messageInput.setText("");
                    updateChatMetadata(text, timestamp);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ChatActivity.this, "Failed to send message", Toast.LENGTH_SHORT).show();
                });

        // Animation
        sendBtn.animate().scaleX(1.2f).scaleY(1.2f).setDuration(100).withEndAction(() -> {
            sendBtn.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();
        }).start();
    }

    private void updateChatMetadata(String lastMsg, long timestamp) {
        Map<String, Object> update = new HashMap<>();
        update.put("lastMessage", lastMsg);
        update.put("lastMessageTime", String.valueOf(timestamp)); // You might want to format this
        update.put("user1", currentUserId);
        update.put("user2", otherUserId);

        mDatabase.child("chats").child(chatRoomId).updateChildren(update);
    }
}
