package com.example.volunteersmatch.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

public class Event {
    @DocumentId public String id;
    public String title;
    public String description;
    public String category;
    public String location;
    public double latitude;
    public double longitude;
    public Timestamp startAt;
    public Timestamp endAt;
    public double durationHours;
    public int places;
    public int confirmedCount;
    public String associationId;
    public String associationName;
    public String status;

    public Event() {}   // required by Firestore

    public int spotsLeft() {
        return Math.max(0, places - confirmedCount);
    }
}