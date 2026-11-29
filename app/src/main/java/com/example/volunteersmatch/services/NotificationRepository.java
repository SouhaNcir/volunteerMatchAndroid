package com.example.volunteersmatch.services;

import android.util.Log;

import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.models.AppNotification;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationRepository {

    private static final String TAG = "NotificationRepo";

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final CollectionReference col = db.collection(Constants.COL_NOTIFICATIONS);

    private Map<String, Object> build(String userId, String title, String message,
                                      String type, String eventId) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("title", title);
        data.put("message", message);
        data.put("type", type);
        data.put("eventId", eventId);
        data.put("read", false);
        data.put("createdAt", Timestamp.now());
        return data;
    }

    /** Fire and forget: a failed notification must never block the main action. */
    public void send(String userId, String title, String message, String type, String eventId) {
        if (userId == null) return;
        col.add(build(userId, title, message, type, eventId))
                .addOnFailureListener(e -> Log.w(TAG, "Notification failed: " + e.getMessage()));
    }

    /** Real-time notifications of one user, newest first (sorted in Java, no index needed). */
    public ListenerRegistration listenMine(String userId, EventRepository.Callback<List<AppNotification>> cb) {
        return col.whereEqualTo("userId", userId).addSnapshotListener((snap, error) -> {
            if (error != null) {
                cb.onError(error.getMessage());
                return;
            }
            if (snap == null) return;
            List<AppNotification> list = snap.toObjects(AppNotification.class);
            Collections.sort(list, (a, b) -> {
                if (a.createdAt == null || b.createdAt == null) return 0;
                return b.createdAt.compareTo(a.createdAt);
            });
            cb.onSuccess(list);
        });
    }

    public void markRead(String notificationId) {
        col.document(notificationId).update("read", true);
    }

    public void markAllRead(List<AppNotification> list) {
        WriteBatch batch = db.batch();
        int count = 0;
        for (AppNotification n : list) {
            if (!n.read && n.id != null) {
                batch.update(col.document(n.id), "read", true);
                count++;
            }
        }
        if (count > 0) batch.commit();
    }

    /**
     * Day-before reminders. Called when the participant opens the app.
     * Fixed document ID "reminder_{registrationId}" guarantees one reminder per registration.
     */
    public void checkReminders(String participantId) {
        if (participantId == null) return;
        final long now = System.currentTimeMillis();
        final long limit = now + 24L * 3600L * 1000L;

        db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("participantId", participantId).get()
                .addOnSuccessListener(snap -> {
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        if (!Constants.REG_CONFIRMED.equals(d.getString("status"))) continue;
                        Timestamp start = d.getTimestamp("eventStartAt");
                        if (start == null) continue;
                        long t = start.toDate().getTime();
                        if (t <= now || t > limit) continue;

                        DocumentReference ref = col.document("reminder_" + d.getId());
                        Map<String, Object> data = build(participantId, "Reminder",
                                "\"" + d.getString("eventTitle") + "\" starts "
                                        + DateUtils.shortDate(start) + " at " + DateUtils.time(start)
                                        + ". See you there!",
                                Constants.NOTIF_REMINDER, d.getString("eventId"));
                        ref.get().addOnSuccessListener(existing -> {
                            if (!existing.exists()) ref.set(data);
                        });
                    }
                });
    }
}