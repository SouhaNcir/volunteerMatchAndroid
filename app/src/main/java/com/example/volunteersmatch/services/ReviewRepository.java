package com.example.volunteersmatch.services;

import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.models.Review;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReviewRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final CollectionReference col = db.collection(Constants.COL_REVIEWS);
    private final NotificationRepository notifs = new NotificationRepository();

    /** One review per (event, author, target): the ID itself prevents duplicates. */
    public static String reviewId(String eventId, String authorId, String targetId) {
        return eventId + "_" + authorId + "_" + targetId;
    }

    /** Creates the review, or updates it if it already exists. Requires validated attendance. */
    public void save(Review review, EventRepository.Callback<Void> cb) {
        if (review.rating < 1 || review.rating > 5) {
            cb.onError("Please choose a rating from 1 to 5.");
            return;
        }
        final boolean authorIsAssociation = Constants.ROLE_PARTICIPANT.equals(review.targetRole);
        String participantId = authorIsAssociation ? review.targetId : review.authorId;

        db.collection(Constants.COL_REGISTRATIONS)
                .document(RegistrationRepository.registrationId(review.eventId, participantId)).get()
                .addOnSuccessListener(reg -> {
                    if (!reg.exists() || !Boolean.TRUE.equals(reg.getBoolean("present"))) {
                        cb.onError("Reviews are only possible after validated attendance.");
                        return;
                    }
                    String assocId = reg.getString("associationId");
                    String expected = authorIsAssociation ? review.authorId : review.targetId;
                    if (assocId == null || !assocId.equals(expected)) {
                        cb.onError("You can only review people and organizations linked to this event.");
                        return;
                    }

                    DocumentReference ref = col.document(
                            reviewId(review.eventId, review.authorId, review.targetId));
                    ref.get().addOnSuccessListener(existing -> {
                        if (existing.exists()) {
                            Map<String, Object> upd = new HashMap<>();
                            upd.put("rating", review.rating);
                            upd.put("comment", review.comment);
                            upd.put("updatedAt", Timestamp.now());
                            ref.update(upd)
                                    .addOnSuccessListener(u -> cb.onSuccess(null))
                                    .addOnFailureListener(e -> cb.onError(e.getMessage()));
                        } else {
                            Map<String, Object> data = new HashMap<>();
                            data.put("eventId", review.eventId);
                            data.put("eventTitle", review.eventTitle);
                            data.put("authorId", review.authorId);
                            data.put("authorName", review.authorName);
                            data.put("authorRole", review.authorRole);
                            data.put("targetId", review.targetId);
                            data.put("targetName", review.targetName);
                            data.put("targetRole", review.targetRole);
                            data.put("rating", review.rating);
                            data.put("comment", review.comment);
                            data.put("createdAt", Timestamp.now());
                            data.put("updatedAt", null);
                            ref.set(data)
                                    .addOnSuccessListener(u -> {
                                        notifs.send(review.targetId, "New review",
                                                review.authorName + " left you " + review.rating
                                                        + "/5 for \"" + review.eventTitle + "\".",
                                                Constants.NOTIF_REVIEW, review.eventId);
                                        cb.onSuccess(null);
                                    })
                                    .addOnFailureListener(e -> cb.onError(e.getMessage()));
                        }
                    }).addOnFailureListener(e -> cb.onError(e.getMessage()));
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void delete(String reviewId, EventRepository.Callback<Void> cb) {
        col.document(reviewId).delete()
                .addOnSuccessListener(u -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public ListenerRegistration listenWrittenBy(String authorId,
                                                EventRepository.Callback<List<Review>> cb) {
        return col.whereEqualTo("authorId", authorId).addSnapshotListener((snap, error) -> {
            if (error != null) {
                cb.onError(error.getMessage());
                return;
            }
            if (snap == null) return;
            cb.onSuccess(snap.toObjects(Review.class));
        });
    }

    public ListenerRegistration listenReceivedBy(String targetId,
                                                 EventRepository.Callback<List<Review>> cb) {
        return col.whereEqualTo("targetId", targetId).addSnapshotListener((snap, error) -> {
            if (error != null) {
                cb.onError(error.getMessage());
                return;
            }
            if (snap == null) return;
            cb.onSuccess(snap.toObjects(Review.class));
        });
    }
}