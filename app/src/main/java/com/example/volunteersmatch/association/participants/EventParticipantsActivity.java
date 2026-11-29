package com.example.volunteersmatch.association.participants;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.adapters.RequestAdapter;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityEventParticipantsBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.models.Registration;
import com.example.volunteersmatch.models.Review;
import com.example.volunteersmatch.reviews.ReviewDialog;
import com.example.volunteersmatch.services.EventRepository;
import com.example.volunteersmatch.services.RegistrationRepository;
import com.example.volunteersmatch.services.ReviewRepository;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class EventParticipantsActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "event_id";

    private static final int TAB_REQUESTS = 0;
    private static final int TAB_CONFIRMED = 1;
    private static final int TAB_WAITLIST = 2;

    private ActivityEventParticipantsBinding binding;
    private final EventRepository eventRepo = new EventRepository();
    private final RegistrationRepository regRepo = new RegistrationRepository();
    private final ReviewRepository reviewRepo = new ReviewRepository();
    private ListenerRegistration listener;
    private ListenerRegistration eventListener;
    private ListenerRegistration reviewListener;
    private RequestAdapter adapter;
    private SessionManager session;

    private String eventId;
    private Event event;
    private int tab = TAB_REQUESTS;
    private final List<Registration> all = new ArrayList<>();
    private final Map<String, Review> myReviews = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEventParticipantsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());
        session = new SessionManager(this);

        eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (eventId == null) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new RequestAdapter(new RequestAdapter.Listener() {
            @Override
            public void onAccept(Registration r) {
                regRepo.accept(r, result(R.string.toast_accepted));
            }

            @Override
            public void onReject(Registration r) {
                regRepo.refuse(r, result(R.string.toast_refused));
            }

            @Override
            public void onAttendance(Registration r, boolean present) {
                regRepo.setAttendance(r, present, result(R.string.toast_attendance_saved));
            }

            @Override
            public void onReview(Registration r) {
                openReview(r);
            }
        });
        binding.recycler.setLayoutManager(new LinearLayoutManager(this));
        binding.recycler.setAdapter(adapter);

        binding.toggleGroup.check(R.id.btn_tab_requests);
        binding.toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btn_tab_confirmed) tab = TAB_CONFIRMED;
            else if (checkedId == R.id.btn_tab_waitlist) tab = TAB_WAITLIST;
            else tab = TAB_REQUESTS;
            refresh();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (eventId == null) return;

        // Live event: places change when someone is accepted/cancels or the association edits the event.
        eventListener = eventRepo.listenEvent(eventId, new EventRepository.Callback<Event>() {
            @Override
            public void onSuccess(Event e) {
                event = e;
                binding.txtEvent.setText(e.title + " · " + DateUtils.dayMonth(e.startAt));
                refresh();
            }

            @Override
            public void onError(String message) {
                toast(getString(R.string.err_generic, message));
            }
        });

        listener = regRepo.listenEventRegistrations(eventId, new EventRepository.Callback<List<Registration>>() {
            @Override
            public void onSuccess(List<Registration> list) {
                all.clear();
                all.addAll(list);
                refresh();
            }

            @Override
            public void onError(String message) {
                toast(getString(R.string.err_generic, message));
            }
        });

        reviewListener = reviewRepo.listenWrittenBy(session.getUserId(),
                new EventRepository.Callback<List<Review>>() {
                    @Override
                    public void onSuccess(List<Review> list) {
                        myReviews.clear();
                        for (Review rv : list) myReviews.put(rv.id, rv);
                        adapter.setReviewedKeys(new HashSet<>(myReviews.keySet()));
                    }

                    @Override
                    public void onError(String message) {}
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (eventListener != null) {
            eventListener.remove();
            eventListener = null;
        }
        if (listener != null) {
            listener.remove();
            listener = null;
        }
        if (reviewListener != null) {
            reviewListener.remove();
            reviewListener = null;
        }
    }

    private void refresh() {
        List<Registration> requests = new ArrayList<>();
        List<Registration> confirmed = new ArrayList<>();
        List<Registration> waitlist = new ArrayList<>();
        for (Registration r : all) {
            if (Constants.REG_PENDING.equals(r.status)) requests.add(r);
            else if (Constants.REG_CONFIRMED.equals(r.status)) confirmed.add(r);
            else if (Constants.REG_WAITLIST.equals(r.status)) waitlist.add(r);
        }
        sortByArrival(requests);
        sortByArrival(confirmed);
        sortByArrival(waitlist);

        binding.btnTabRequests.setText(getString(R.string.tab_requests, requests.size()));
        binding.btnTabConfirmed.setText(getString(R.string.tab_confirmed, confirmed.size()));
        binding.btnTabWaitlist.setText(getString(R.string.tab_waitlist, waitlist.size()));

        List<Registration> shown;
        int emptyText;
        if (tab == TAB_CONFIRMED) {
            shown = confirmed;
            emptyText = R.string.empty_confirmed;
        } else if (tab == TAB_WAITLIST) {
            shown = waitlist;
            emptyText = R.string.empty_waitlist;
        } else {
            shown = requests;
            emptyText = R.string.empty_requests;
        }

        boolean full = event != null && event.spotsLeft() == 0;
        adapter.setFull(full);
        adapter.submit(shown);

        binding.txtEmpty.setText(emptyText);
        binding.txtEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);

        if (tab == TAB_CONFIRMED) {
            binding.txtNote.setText(R.string.attendance_note);
            binding.txtNote.setVisibility(View.VISIBLE);
        } else if (full && !shown.isEmpty()) {
            binding.txtNote.setText(R.string.note_full);
            binding.txtNote.setVisibility(View.VISIBLE);
        } else {
            binding.txtNote.setVisibility(View.GONE);
        }
    }

    private void sortByArrival(List<Registration> list) {
        Collections.sort(list, (a, b) -> {
            if (a.createdAt == null || b.createdAt == null) return 0;
            return a.createdAt.compareTo(b.createdAt);
        });
    }

    // ---------- Review ----------

    private void openReview(Registration r) {
        final String id = ReviewRepository.reviewId(r.eventId, session.getUserId(), r.participantId);
        Review existing = myReviews.get(id);

        ReviewDialog.show(this, getString(R.string.review_title_volunteer, r.participantName), existing,
                new ReviewDialog.Listener() {
                    @Override
                    public void onSave(int rating, String comment) {
                        Review rv = new Review();
                        rv.eventId = r.eventId;
                        rv.eventTitle = r.eventTitle;
                        rv.authorId = session.getUserId();
                        rv.authorName = session.getUserName();
                        rv.authorRole = Constants.ROLE_ASSOCIATION;
                        rv.targetId = r.participantId;
                        rv.targetName = r.participantName;
                        rv.targetRole = Constants.ROLE_PARTICIPANT;
                        rv.rating = rating;
                        rv.comment = comment;
                        reviewRepo.save(rv, result(R.string.toast_review_saved));
                    }

                    @Override
                    public void onDelete() {
                        reviewRepo.delete(id, result(R.string.toast_review_deleted));
                    }
                });
    }

    private EventRepository.Callback<Void> result(@StringRes int successText) {
        return new EventRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                Toast.makeText(EventParticipantsActivity.this, successText, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        };
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}