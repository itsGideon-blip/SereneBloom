package com.example.serenebloom;

import com.google.firebase.Timestamp;

public class ChatMeta {

    private String chatId;
    private String clientId;
    private String volunteerId;
    private String lastMessage;

    // ✅ FIXED TYPES
    private Timestamp updatedAt;

    public ChatMeta() {
        // Required empty constructor
    }

    public String getChatId() {
        return chatId;
    }

    public String getClientId() {
        return clientId;
    }

    public String getVolunteerId() {
        return volunteerId;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    // 🔥 SAFE HELPER (USE THIS IN UI)
    public long getUpdatedAtMillis() {
        return updatedAt != null ? updatedAt.toDate().getTime() : 0L;
    }
}