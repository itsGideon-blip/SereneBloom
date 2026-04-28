package com.example.serenebloom;

import com.google.firebase.Timestamp;

public class ChatMessage {

    private String senderId;
    private String text;

    // ✅ FIXED TYPE
    private Timestamp createdAt;

    public ChatMessage() {
        // Required empty constructor
    }

    public String getSenderId() {
        return senderId;
    }

    public String getText() {
        return text;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    // ✅ SAFE helper (VERY IMPORTANT)
    public long getCreatedAtMillis() {
        return createdAt != null ? createdAt.toDate().getTime() : 0L;
    }
}