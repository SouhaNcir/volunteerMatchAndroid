package com.example.volunteermatch.firebase;

import androidx.annotation.StringRes;

import com.example.volunteermatch.models.Event;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class EventRepository {

    public static final String COLLECTION_EVENTS = "events";

    // Résultat d'une lecture
    public interface EventsCallback {
        void onLoaded(List<Event> events);

        void onError(@StringRes int messageResId);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // ------------------------------------------------------------
    // Événements à venir (date d'aujourd'hui ou plus tard), triés par date
    // ------------------------------------------------------------
    public void getUpcomingEvents(EventsCallback callback) {
        db.collection(COLLECTION_EVENTS).get()
                .addOnSuccessListener(snapshot -> {
                    Date startOfToday = startOfToday();
                    List<Event> events = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Event event;
                        try {
                            event = doc.toObject(Event.class);
                        } catch (RuntimeException e) {
                            continue;   // document mal formé : on l'ignore
                        }
                        if (event == null) continue;

                        event.setId(doc.getId());

                        // On ignore les événements passés
                        if (event.getDate() != null && event.getDate().before(startOfToday)) {
                            continue;
                        }
                        events.add(event);
                    }

                    // Tri par date croissante ; sans date : à la fin
                    Collections.sort(events, (a, b) -> {
                        if (a.getDate() == null && b.getDate() == null) return 0;
                        if (a.getDate() == null) return 1;
                        if (b.getDate() == null) return -1;
                        return a.getDate().compareTo(b.getDate());
                    });

                    callback.onLoaded(events);
                })
                .addOnFailureListener(e -> callback.onError(AuthManager.errorMessage(e)));
    }

    // Aujourd'hui à 00:00
    private Date startOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}