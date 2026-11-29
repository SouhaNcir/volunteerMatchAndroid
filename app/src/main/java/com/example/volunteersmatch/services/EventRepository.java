package com.example.volunteersmatch.services;

import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.models.Event;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EventRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final CollectionReference events = db.collection(Constants.COL_EVENTS);
    private final NotificationRepository notifs = new NotificationRepository();

    public void createEvent(Event event, Callback<String> cb) {
        events.add(event)
                .addOnSuccessListener(ref -> cb.onSuccess(ref.getId()))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void getEvent(String eventId, Callback<Event> cb) {
        events.document(eventId).get()
                .addOnSuccessListener(doc -> {
                    Event e = doc.toObject(Event.class);
                    if (e == null) cb.onError("Event not found");
                    else cb.onSuccess(e);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    /** Real-time list of one association's events (no composite index needed). */
    public ListenerRegistration listenAssociationEvents(String associationId,
                                                        Callback<List<Event>> cb) {
        return events.whereEqualTo("associationId", associationId)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) {
                        cb.onError(error.getMessage());
                        return;
                    }
                    if (snap == null) return;
                    cb.onSuccess(snap.toObjects(Event.class));
                });
    }

    /** Real-time list of all ACTIVE events (filtering/sorting is done in Java, no index needed). */
    public ListenerRegistration listenActiveEvents(Callback<List<Event>> cb) {
        return events.whereEqualTo("status", Constants.EVENT_ACTIVE)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) {
                        cb.onError(error.getMessage());
                        return;
                    }
                    if (snap == null) return;
                    cb.onSuccess(snap.toObjects(Event.class));
                });
    }

    /** Real-time listener on a single event. */
    public ListenerRegistration listenEvent(String eventId, Callback<Event> cb) {
        return events.document(eventId).addSnapshotListener((doc, error) -> {
            if (error != null) {
                cb.onError(error.getMessage());
                return;
            }
            if (doc == null || !doc.exists()) {
                cb.onError("Event not found");
                return;
            }
            cb.onSuccess(doc.toObject(Event.class));
        });
    }

    private static boolean isActive(String status) {
        return Constants.REG_PENDING.equals(status)
                || Constants.REG_CONFIRMED.equals(status)
                || Constants.REG_WAITLIST.equals(status);
    }

    private static boolean changed(DocumentSnapshot old, Map<String, Object> fields, String key) {
        if (!fields.containsKey(key)) return false;
        Object o = old.get(key);
        Object n = fields.get(key);
        return o == null ? n != null : !o.equals(n);
    }

    /** Updates the event and the copies in its registrations. Notifies volunteers of important changes. */
    public void updateEvent(String eventId, Map<String, Object> fields, Callback<Void> cb) {
        events.document(eventId).get().addOnSuccessListener(evDoc ->
                        db.collection(Constants.COL_REGISTRATIONS)
                                .whereEqualTo("eventId", eventId).get()
                                .addOnSuccessListener(snap -> {
                                    final boolean important = changed(evDoc, fields, "title")
                                            || changed(evDoc, fields, "location")
                                            || changed(evDoc, fields, "startAt")
                                            || changed(evDoc, fields, "endAt");
                                    final String title = fields.get("title") != null
                                            ? (String) fields.get("title") : evDoc.getString("title");

                                    WriteBatch batch = db.batch();
                                    batch.update(events.document(eventId), fields);

                                    Map<String, Object> copy = new HashMap<>();
                                    if (fields.containsKey("title")) copy.put("eventTitle", fields.get("title"));
                                    if (fields.containsKey("startAt")) copy.put("eventStartAt", fields.get("startAt"));
                                    if (fields.containsKey("endAt")) copy.put("eventEndAt", fields.get("endAt"));

                                    List<String> toNotify = new ArrayList<>();
                                    for (DocumentSnapshot d : snap.getDocuments()) {
                                        if (!copy.isEmpty()) batch.update(d.getReference(), copy);
                                        if (isActive(d.getString("status"))) {
                                            toNotify.add(d.getString("participantId"));
                                        }
                                    }

                                    batch.commit()
                                            .addOnSuccessListener(u -> {
                                                if (important) {
                                                    for (String pid : toNotify) {
                                                        notifs.send(pid, "Event updated",
                                                                "\"" + title + "\" has changed. Check the new date, time or location.",
                                                                Constants.NOTIF_EVENT_UPDATED, eventId);
                                                    }
                                                }
                                                cb.onSuccess(null);
                                            })
                                            .addOnFailureListener(e -> cb.onError(e.getMessage()));
                                })
                                .addOnFailureListener(e -> cb.onError(e.getMessage())))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    /** Cancels the event, releases all active registrations and notifies the volunteers. */
    public void cancelEvent(String eventId, Callback<Void> cb) {
        db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("eventId", eventId).get()
                .addOnSuccessListener(snap -> {
                    WriteBatch batch = db.batch();
                    batch.update(events.document(eventId), "status", Constants.EVENT_CANCELLED);

                    List<String[]> toNotify = new ArrayList<>();   // {participantId, eventTitle}
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        if (isActive(d.getString("status"))) {
                            batch.update(d.getReference(), "status", Constants.REG_CANCELLED);
                            toNotify.add(new String[]{d.getString("participantId"), d.getString("eventTitle")});
                        }
                    }
                    batch.commit()
                            .addOnSuccessListener(u -> {
                                for (String[] p : toNotify) {
                                    notifs.send(p[0], "Event cancelled",
                                            "\"" + p[1] + "\" has been cancelled by the organizer.",
                                            Constants.NOTIF_EVENT_CANCELLED, eventId);
                                }
                                cb.onSuccess(null);
                            })
                            .addOnFailureListener(e -> cb.onError(e.getMessage()));
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }
}