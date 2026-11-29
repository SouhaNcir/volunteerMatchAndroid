package com.example.volunteersmatch.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

public class Review {
    @DocumentId public String id;
    public String eventId;
    public String eventTitle;
    public String authorId;
    public String authorName;
    public String authorRole;
    public String targetId;
    public String targetName;
    public String targetRole;
    public int rating;
    public String comment;
    public Timestamp createdAt;
    public Timestamp updatedAt;

    public Review() {}   // required by Firestore
}