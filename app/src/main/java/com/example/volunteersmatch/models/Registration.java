package com.example.volunteersmatch.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

public class Registration {
    @DocumentId public String id;
    public String eventId;
    public String eventTitle;
    public Timestamp eventStartAt;
    public Timestamp eventEndAt;
    public String associationId;
    public String associationName;
    public String participantId;
    public String participantName;
    public String status;
    public Timestamp createdAt;
    public Boolean present;        // null = not recorded yet
    public double validatedHours;

    public Registration() {}   // required by Firestore
}