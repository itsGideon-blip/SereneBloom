package com.example.serenebloom;

import com.google.firebase.Timestamp;

public class Request {

    private String id;
    private String requestId;
    private String clientId;
    private String title;
    private String description;
    private String status;
    private String volunteerId;
    private Object createdAt;

    public Request() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRequestId() { return requestId; }
    public String getClientId() { return clientId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getVolunteerId() { return volunteerId; }
    public Object getCreatedAt() { return createdAt; }

    public long getCreatedAtMillis() {
        if (createdAt instanceof Timestamp) {
            return ((Timestamp) createdAt).toDate().getTime();
        } else if (createdAt instanceof Long) {
            return (Long) createdAt;
        }
        return 0L;
    }
}