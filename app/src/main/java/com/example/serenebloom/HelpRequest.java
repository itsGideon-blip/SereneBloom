package com.example.serenebloom;

import com.google.firebase.Timestamp;

public class HelpRequest {

    private String id;
    private String requestId;
    private String title;
    private String description;
    private String clientId;
    private String volunteerId;
    private String chosenVolunteerId;
    private String status;
    private Object createdAt; // ✅ Changed from long to Object

    public HelpRequest() {}

    public String getId() { return id; }
    public String getRequestId() { return requestId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getClientId() { return clientId; }
    public String getVolunteerId() { return volunteerId; }
    public String getChosenVolunteerId() { return chosenVolunteerId; }
    public String getStatus() { return status; }
    public Object getCreatedAt() { return createdAt; }

    public void setId(String id) { this.id = id; }

    // ✅ Safe helper to get millis regardless of stored type
    public long getCreatedAtMillis() {
        if (createdAt instanceof Timestamp) {
            return ((Timestamp) createdAt).toDate().getTime();
        } else if (createdAt instanceof Long) {
            return (Long) createdAt;
        }
        return 0L;
    }
}