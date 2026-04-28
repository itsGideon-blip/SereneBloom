package com.example.serenebloom;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue; // ✅ ADDED
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {

    private static final long SESSION_MS = 15 * 60 * 1000;

    private String chatId;
    private String uid;

    private RecyclerView recycler;
    private EditText input;
    private ImageButton sendBtn;
    private TextView title;
    private TextView timerText;

    private MaterialButton btnCloseChat;
    private MaterialCardView breathingCard;
    private MaterialButton btnSendBreathing;

    private Chip chip1, chip2, chip3, chip4;

    private final List<ChatMessage> messages = new ArrayList<>();
    private ChatMessageAdapter adapter;

    private FirebaseFirestore db;
    private CountDownTimer countDownTimer;
    private boolean isClosed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        chatId = getIntent().getStringExtra("chatId");
        uid = FirebaseAuth.getInstance().getUid();
        db = FirebaseFirestore.getInstance();

        title = findViewById(R.id.chatTitle);
        timerText = findViewById(R.id.chatTimerText);
        recycler = findViewById(R.id.chatRecycler);
        input = findViewById(R.id.chatInput);
        sendBtn = findViewById(R.id.chatSendBtn);
        btnCloseChat = findViewById(R.id.btnCloseChat);
        breathingCard = findViewById(R.id.breathingCard);
        btnSendBreathing = findViewById(R.id.btnSendBreathing);

        chip1 = findViewById(R.id.chipReply1);
        chip2 = findViewById(R.id.chipReply2);
        chip3 = findViewById(R.id.chipReply3);
        chip4 = findViewById(R.id.chipReply4);

        title.setText("Support Chat");

        adapter = new ChatMessageAdapter(messages, uid);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(false);
        recycler.setLayoutManager(layoutManager);
        recycler.setAdapter(adapter);

        setupQuickReplies();
        setupBreathingButton();

        btnCloseChat.setOnClickListener(v -> closeConversation());
        sendBtn.setOnClickListener(v -> sendMessage());

        initChatMetaAndTimer();
        loadMessages();
    }

    private void setupQuickReplies() {
        chip1.setOnClickListener(v -> sendMessageText(chip1.getText().toString()));
        chip2.setOnClickListener(v -> sendMessageText(chip2.getText().toString()));
        chip3.setOnClickListener(v -> sendMessageText(chip3.getText().toString()));
        chip4.setOnClickListener(v -> sendMessageText(chip4.getText().toString()));
    }

    private void setupBreathingButton() {
        btnSendBreathing.setOnClickListener(v -> {
            String msg = "Let’s try 4–4–6 breathing together: inhale 4s, hold 4s, exhale 6s. Repeat 4 times.";
            sendMessageText(msg);
            breathingCard.setVisibility(MaterialCardView.GONE);
        });
    }

    private void initChatMetaAndTimer() {
        if (chatId == null || uid == null) {
            Toast.makeText(this, "Chat not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db.collection("chats").document(chatId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        long startedAt = System.currentTimeMillis();

                        Map<String, Object> meta = new HashMap<>();
                        meta.put("status", "active");
                        meta.put("startedAt", startedAt);
                        meta.put("updatedAt", startedAt);

                        db.collection("chats").document(chatId).set(meta);
                        setChatClosedUI(false);
                        startSessionTimer(startedAt);
                        return;
                    }

                    String status = doc.getString("status");
                    Long startedAt = doc.getLong("startedAt");

                    if (startedAt == null) {
                        startedAt = System.currentTimeMillis();
                        db.collection("chats").document(chatId).update("startedAt", startedAt);
                    }

                    setChatClosedUI("closed".equalsIgnoreCase(status));
                    startSessionTimer(startedAt);
                });
    }

    private void startSessionTimer(long startAtMs) {
        long now = System.currentTimeMillis();
        long elapsed = now - startAtMs;
        long remaining = Math.max(0, SESSION_MS - elapsed);

        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        countDownTimer = new CountDownTimer(remaining, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                long minutes = seconds / 60;
                long secs = seconds % 60;
                timerText.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, secs));
            }

            @Override
            public void onFinish() {
                timerText.setText("00:00");
                Toast.makeText(ChatActivity.this,
                        "Session time reached. Consider wrapping up.",
                        Toast.LENGTH_LONG).show();
            }
        }.start();
    }

    private void closeConversation() {
        if (chatId == null || uid == null) return;

        db.collection("chats").document(chatId)
                .update(
                        "status", "closed",
                        "closedAt", FieldValue.serverTimestamp(), // ✅ FIXED
                        "closedBy", uid
                )
                .addOnSuccessListener(unused -> {
                    setChatClosedUI(true);
                    Toast.makeText(this, "Conversation closed.", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void setChatClosedUI(boolean closed) {
        isClosed = closed;
        sendBtn.setEnabled(!closed);
        input.setEnabled(!closed);
        chip1.setEnabled(!closed);
        chip2.setEnabled(!closed);
        chip3.setEnabled(!closed);
        chip4.setEnabled(!closed);

        if (closed) {
            breathingCard.setVisibility(MaterialCardView.GONE);
        }
    }

    private void loadMessages() {
        db.collection("chats").document(chatId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;

                    messages.clear();

                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        ChatMessage message = doc.toObject(ChatMessage.class);
                        if (message != null) {
                            messages.add(message);
                        }
                    }

                    adapter.notifyDataSetChanged();

                    if (!messages.isEmpty()) {
                        recycler.scrollToPosition(messages.size() - 1);
                    }

                    maybeShowBreathingSuggestion();
                });
    }

    private void maybeShowBreathingSuggestion() {
        if (messages.isEmpty() || uid == null || isClosed) {
            breathingCard.setVisibility(MaterialCardView.GONE);
            return;
        }

        ChatMessage last = messages.get(messages.size() - 1);

        if (last == null || uid.equals(last.getSenderId())) {
            breathingCard.setVisibility(MaterialCardView.GONE);
            return;
        }

        String text = last.getText() == null ? "" : last.getText().toLowerCase(Locale.getDefault());

        boolean trigger = text.contains("panic")
                || text.contains("anxious")
                || text.contains("overwhelmed");

        breathingCard.setVisibility(trigger ? MaterialCardView.VISIBLE : MaterialCardView.GONE);
    }

    private void sendMessage() {
        String text = input.getText() != null ? input.getText().toString().trim() : "";
        sendMessageText(text);
    }

    private void sendMessageText(String text) {
        if (isClosed) {
            Toast.makeText(this, "Chat is closed.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(text) || uid == null || chatId == null) {
            return;
        }

        Map<String, Object> msg = new HashMap<>();
        msg.put("senderId", uid);
        msg.put("text", text);
        msg.put("createdAt", FieldValue.serverTimestamp()); // ✅ FIXED

        input.setText("");

        db.collection("chats").document(chatId)
                .collection("messages")
                .add(msg)
                .addOnSuccessListener(ref -> {

                    Map<String, Object> chatUpdate = new HashMap<>();
                    chatUpdate.put("lastMessage", text);
                    chatUpdate.put("updatedAt", FieldValue.serverTimestamp());

                    db.collection("chats").document(chatId).update(chatUpdate);

                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Send failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}