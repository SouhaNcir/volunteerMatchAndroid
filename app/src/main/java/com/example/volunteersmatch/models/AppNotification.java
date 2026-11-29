package com.example.volunteersmatch.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

public class AppNotification {
    @DocumentId public String id;
    public String userId;
    public String title;
    public String message;
    public String type;
    public String eventId;
    public boolean read;
    public Timestamp createdAt;

    public AppNotification() {}   // required by Firestore
}