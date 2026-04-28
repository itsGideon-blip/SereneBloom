package com.example.serenebloom;

public class VolunteerProfile {
    private String volunteerId;
    private String name;
    private String bio;
    private String specialties;
    private String languages;
    private boolean availability;
    private double rating;

    public VolunteerProfile() {}

    public String getVolunteerId() { return volunteerId; }
    public void setVolunteerId(String volunteerId) { this.volunteerId = volunteerId; }

    public String getName() { return name; }
    public String getBio() { return bio; }
    public String getSpecialties() { return specialties; }
    public String getLanguages() { return languages; }
    public boolean isAvailability() { return availability; }
    public double getRating() { return rating; }
}