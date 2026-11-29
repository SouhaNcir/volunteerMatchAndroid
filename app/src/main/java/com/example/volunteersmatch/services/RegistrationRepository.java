package com.example.volunteersmatch.services;

import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.models.Registration;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RegistrationRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final CollectionReference regs = db.collection(Constants.COL_REGISTRATIONS);
    private final NotificationRepository notifs = new NotificationRepository();

    /** One registration per (event, participant): the ID itself prevents duplicates. */
    public static String registrationId(String eventId, String participantId) {
        return eventId + "_" + participantId;
    }

    /** A registration is "past" once the event ended or attendance has been recorded. */
    public static boolean isPast(Registration r) {
        return r.present != null || (r.eventEndAt != null && r.eventEndAt.toDate().before(new Date()));
    }

    // ---------- Listening ----------

    /** Emits null when the participant has no registration for this event. */
    public ListenerRegistration listenMyRegistration(String eventId, String participantId,
                                                     EventRepository.Callback<Registration> cb) {
        return regs.document(registrationId(eventId, participantId))
                .addSnapshotListener((doc, error) -> {
                    if (error != null) {
                        cb.onError(error.getMessage());
                        return;
                    }
                    if (doc == null || !doc.exists()) {
                        cb.onSuccess(null);
                    } else {
                        cb.onSuccess(doc.toObject(Registration.class));
                    }
                });
    }

    public ListenerRegistration listenEventRegistrations(String eventId,
                                                         EventRepository.Callback<List<Registration>> cb) {
        return regs.whereEqualTo("eventId", eventId).addSnapshotListener((snap, error) -> {
            if (error != null) {
                cb.onError(error.getMessage());
                return;
            }
            if (snap == null) return;
            cb.onSuccess(snap.toObjects(Registration.class));
        });
    }

    public ListenerRegistration listenMyRegistrations(String participantId,
                                                      EventRepository.Callback<List<Registration>> cb) {
        return regs.whereEqualTo("participantId", participantId).addSnapshotListener((snap, error) -> {
            if (error != null) {
                cb.onError(error.getMessage());
                return;
            }
            if (snap == null) return;
            cb.onSuccess(snap.toObjects(Registration.class));
        });
    }

    // ---------- Join ----------

    /** On success, returns the resulting status: PENDING or WAITLIST. */
    public void register(Event event, String participantId, String participantName,
                         EventRepository.Callback<String> cb) {
        DocumentReference ref = regs.document(registrationId(event.id, participantId));

        ref.get().addOnSuccessListener(existing -> {
            if (existing.exists()) {
                String s = existing.getString("status");
                if (Constants.REG_REFUSED.equals(s)) {
                    cb.onError("Your request for this event was declined.");
                    return;
                }
                if (!Constants.REG_CANCELLED.equals(s)) {
                    cb.onError("You are already registered for this event.");
                    return;
                }
            }
            checkOverlapThenCreate(event, ref, participantId, participantName, cb);
        }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    private void checkOverlapThenCreate(Event event, DocumentReference ref, String participantId,
                                        String participantName, EventRepository.Callback<String> cb) {
        regs.whereEqualTo("participantId", participantId).get().addOnSuccessListener(snap -> {
            for (DocumentSnapshot d : snap.getDocuments()) {
                String s = d.getString("status");
                boolean active = Constants.REG_PENDING.equals(s) || Constants.REG_CONFIRMED.equals(s);
                if (!active || event.id.equals(d.getString("eventId"))) continue;

                Timestamp otherStart = d.getTimestamp("eventStartAt");
                Timestamp otherEnd = d.getTimestamp("eventEndAt");
                if (otherStart != null && otherEnd != null
                        && DateUtils.overlaps(event.startAt, event.endAt, otherStart, otherEnd)) {
                    cb.onError("This event overlaps with \"" + d.getString("eventTitle")
                            + "\", which you are already registered for.");
                    return;
                }
            }
            createRegistration(event, ref, participantId, participantName, cb);
        }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    private void createRegistration(Event event, DocumentReference ref, String participantId,
                                    String participantName, EventRepository.Callback<String> cb) {
        // Re-read the event so the place count is fresh.
        db.collection(Constants.COL_EVENTS).document(event.id).get().addOnSuccessListener(doc -> {
            Event fresh = doc.toObject(Event.class);
            if (fresh == null || !Constants.EVENT_ACTIVE.equals(fresh.status)) {
                cb.onError("This event is no longer available.");
                return;
            }
            if (fresh.endAt.toDate().before(new Date())) {
                cb.onError("This event has already ended.");
                return;
            }

            Registration r = new Registration();
            r.eventId = fresh.id;
            r.eventTitle = fresh.title;
            r.eventStartAt = fresh.startAt;
            r.eventEndAt = fresh.endAt;
            r.associationId = fresh.associationId;
            r.associationName = fresh.associationName;
            r.participantId = participantId;
            r.participantName = participantName;
            r.status = fresh.spotsLeft() > 0 ? Constants.REG_PENDING : Constants.REG_WAITLIST;
            r.createdAt = Timestamp.now();
            r.present = null;
            r.validatedHours = 0;

            ref.set(r)
                    .addOnSuccessListener(u -> {
                        boolean wait = Constants.REG_WAITLIST.equals(r.status);
                        notifs.send(participantId,
                                wait ? "You're on the waiting list" : "Request sent",
                                wait ? "\"" + fresh.title + "\" is full. We'll tell you if a spot opens."
                                        : "Your request for \"" + fresh.title + "\" is with "
                                          + fresh.associationName + ".",
                                Constants.NOTIF_REQUEST, fresh.id);
                        notifs.send(fresh.associationId, "New volunteer request",
                                participantName + (wait ? " joined the waiting list for \"" : " wants to join \"")
                                        + fresh.title + "\".",
                                Constants.NOTIF_REQUEST, fresh.id);
                        cb.onSuccess(r.status);
                    })
                    .addOnFailureListener(e -> cb.onError(e.getMessage()));
        }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ---------- Association actions ----------

    /** Accepts a PENDING request or promotes a WAITLIST one. Checks the places inside a transaction. */
    public void accept(Registration reg, EventRepository.Callback<Void> cb) {
        DocumentReference regRef = regs.document(reg.id);
        DocumentReference evRef = db.collection(Constants.COL_EVENTS).document(reg.eventId);
        final boolean promoted = Constants.REG_WAITLIST.equals(reg.status);

        db.runTransaction(tx -> {
            DocumentSnapshot regSnap = tx.get(regRef);
            DocumentSnapshot evSnap = tx.get(evRef);

            String s = regSnap.getString("status");
            if (!Constants.REG_PENDING.equals(s) && !Constants.REG_WAITLIST.equals(s)) {
                throw new FirebaseFirestoreException("This request was already handled.",
                        FirebaseFirestoreException.Code.ABORTED);
            }
            Long places = evSnap.getLong("places");
            Long confirmed = evSnap.getLong("confirmedCount");
            long p = places == null ? 0 : places;
            long c = confirmed == null ? 0 : confirmed;
            if (c >= p) {
                throw new FirebaseFirestoreException(
                        "The event is full. Increase the number of places first.",
                        FirebaseFirestoreException.Code.ABORTED);
            }
            tx.update(evRef, "confirmedCount", c + 1);
            tx.update(regRef, "status", Constants.REG_CONFIRMED);
            return null;
        }).addOnSuccessListener(r -> {
            notifs.send(reg.participantId,
                    promoted ? "A spot opened up!" : "You're confirmed!",
                    promoted ? "You moved from the waiting list to the confirmed list for \"" + reg.eventTitle + "\"."
                            : reg.associationName + " accepted your request for \"" + reg.eventTitle + "\".",
                    Constants.NOTIF_CONFIRMED, reg.eventId);
            cb.onSuccess(null);
        }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void refuse(Registration reg, EventRepository.Callback<Void> cb) {
        regs.document(reg.id).update("status", Constants.REG_REFUSED)
                .addOnSuccessListener(u -> {
                    notifs.send(reg.participantId, "Request declined",
                            reg.associationName + " couldn't accept your request for \""
                                    + reg.eventTitle + "\". There's always another way to help.",
                            Constants.NOTIF_REFUSED, reg.eventId);
                    cb.onSuccess(null);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    /** Present = event hours validated, absent = 0 hours. */
    public void setAttendance(Registration reg, boolean present, EventRepository.Callback<Void> cb) {
        if (!Constants.REG_CONFIRMED.equals(reg.status)) {
            cb.onError("Only confirmed volunteers can be marked.");
            return;
        }
        if (!Constants.ALLOW_ATTENDANCE_ANYTIME && reg.eventEndAt != null
                && reg.eventEndAt.toDate().after(new Date())) {
            cb.onError("Attendance can only be recorded after the event ends.");
            return;
        }
        final double hours = present ? DateUtils.hoursBetween(reg.eventStartAt, reg.eventEndAt) : 0;
        Map<String, Object> fields = new HashMap<>();
        fields.put("present", present);
        fields.put("validatedHours", hours);
        regs.document(reg.id).update(fields)
                .addOnSuccessListener(u -> {
                    if (present) {
                        notifs.send(reg.participantId, "Attendance validated",
                                "You earned " + EventUi.formatHours(hours) + " at \"" + reg.eventTitle
                                        + "\". Your certificate is ready in My Events > Past.",
                                Constants.NOTIF_ATTENDANCE, reg.eventId);
                    }
                    cb.onSuccess(null);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ---------- Participant action ----------

    /** Cancels the participation. If it was CONFIRMED, the place is released and the waitlist is notified. */
    public void cancelParticipation(Registration reg, EventRepository.Callback<Void> cb) {
        if (reg.eventStartAt != null && reg.eventStartAt.toDate().before(new Date())) {
            cb.onError("This event has already started.");
            return;
        }
        DocumentReference regRef = regs.document(reg.id);
        DocumentReference evRef = db.collection(Constants.COL_EVENTS).document(reg.eventId);
        final boolean wasConfirmed = Constants.REG_CONFIRMED.equals(reg.status);

        db.runTransaction(tx -> {
            DocumentSnapshot regSnap = tx.get(regRef);
            DocumentSnapshot evSnap = tx.get(evRef);

            String s = regSnap.getString("status");
            if (Constants.REG_CONFIRMED.equals(s) && evSnap.exists()) {
                Long confirmed = evSnap.getLong("confirmedCount");
                long c = confirmed == null ? 0 : confirmed;
                tx.update(evRef, "confirmedCount", Math.max(0, c - 1));
            }
            tx.update(regRef, "status", Constants.REG_CANCELLED);
            return null;
        }).addOnSuccessListener(r -> {
            notifs.send(reg.associationId, "Volunteer cancelled",
                    reg.participantName + " cancelled their place at \"" + reg.eventTitle + "\".",
                    Constants.NOTIF_CANCELLATION, reg.eventId);
            if (wasConfirmed) notifyWaitlist(reg);
            cb.onSuccess(null);
        }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    /** Tells everyone on the waiting list that a place was freed. The association promotes manually. */
    private void notifyWaitlist(Registration reg) {
        regs.whereEqualTo("eventId", reg.eventId).get().addOnSuccessListener(snap -> {
            for (DocumentSnapshot d : snap.getDocuments()) {
                if (Constants.REG_WAITLIST.equals(d.getString("status"))) {
                    notifs.send(d.getString("participantId"), "A spot just opened up",
                            "A place is free for \"" + reg.eventTitle
                                    + "\". The association will review the waiting list.",
                            Constants.NOTIF_SPOT_FREED, reg.eventId);
                }
            }
        });
    }
}