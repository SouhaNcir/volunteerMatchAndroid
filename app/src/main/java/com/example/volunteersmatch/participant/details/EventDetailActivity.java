package com.example.volunteersmatch.participant.details;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityEventDetailBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.models.Registration;
import com.example.volunteersmatch.services.EventRepository;
import com.example.volunteersmatch.services.RegistrationRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Date;
import java.util.Locale;
import android.content.Intent;
import com.example.volunteersmatch.participant.MainParticipantActivity;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import com.example.volunteersmatch.reviews.ReviewsActivity;

public class EventDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "event_id";

    private ActivityEventDetailBinding binding;
    private final EventRepository eventRepo = new EventRepository();
    private final RegistrationRepository regRepo = new RegistrationRepository();
    private ListenerRegistration eventListener;
    private ListenerRegistration regListener;

    private String eventId;
    private String uid;
    private String userName;

    private Event event;
    private Registration myReg;
    private boolean regLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEventDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (eventId == null) {
            finish();
            return;
        }
        SessionManager session = new SessionManager(this);
        uid = session.getUserId();
        userName = session.getUserName();

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnJoin.setOnClickListener(v -> join());
        updateButton();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (eventId == null) return;

        eventListener = eventRepo.listenEvent(eventId, new EventRepository.Callback<Event>() {
            @Override
            public void onSuccess(Event e) {
                event = e;
                bindEvent();
                updateButton();
            }

            @Override
            public void onError(String message) {
                toast(getString(R.string.err_generic, message));
                finish();
            }
        });

        regListener = regRepo.listenMyRegistration(eventId, uid, new EventRepository.Callback<Registration>() {
            @Override
            public void onSuccess(Registration r) {
                myReg = r;
                regLoaded = true;
                updateButton();
            }

            @Override
            public void onError(String message) {
                toast(getString(R.string.err_generic, message));
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (eventListener != null) {
            eventListener.remove();
            eventListener = null;
        }
        if (regListener != null) {
            regListener.remove();
            regListener = null;
        }
    }

    // ---------- UI ----------

    private void bindEvent() {
        Event e = event;
        binding.txtAssociation.setOnClickListener(v -> {
            Intent i = new Intent(this, ReviewsActivity.class);
            i.putExtra(ReviewsActivity.EXTRA_TARGET_ID, e.associationId);
            i.putExtra(ReviewsActivity.EXTRA_TARGET_NAME, e.associationName);
            startActivity(i);
        });
        binding.txtOpenMaps.setOnClickListener(v -> openInMaps(e));
        binding.txtHero.setText(EventUi.emoji(e.category));
        binding.txtHero.getBackground().mutate().setTint(EventUi.color(e.category));
        binding.txtCategory.setText(e.category == null ? "" : e.category.toUpperCase(Locale.ENGLISH));
        binding.txtTitle.setText(e.title);
        binding.txtAssociation.setText(getString(R.string.by_association, e.associationName));
        binding.txtDate.setText(DateUtils.fullDate(e.startAt) + " · " + DateUtils.timeRange(e.startAt, e.endAt));
        binding.txtLocation.setText(e.location);

        if (e.description == null || e.description.isEmpty()) {
            binding.txtDescription.setVisibility(View.GONE);
        } else {
            binding.txtDescription.setVisibility(View.VISIBLE);
            binding.txtDescription.setText(e.description);
        }

        binding.txtVolunteers.setText(getString(R.string.volunteers_count, e.confirmedCount, e.places));
        if (e.spotsLeft() > 0) {
            binding.txtPlaces.setText(getString(R.string.places_available, e.spotsLeft(), hoursText(e.durationHours)));
        } else {
            binding.txtPlaces.setText(R.string.event_full_detail);
        }
    }

    /** 3.0 -> "3", 1.5 -> "1.5" */
    private String hoursText(double h) {
        if (Math.abs(h - Math.rint(h)) < 0.01) return String.valueOf((int) Math.rint(h));
        return String.format(Locale.ENGLISH, "%.1f", h);
    }

    private void updateButton() {
        if (event == null || !regLoaded) {
            styleButton(getString(R.string.loading), R.color.vm_gray_bg, R.color.vm_gray_text, false);
            return;
        }
        if (Constants.EVENT_CANCELLED.equals(event.status)) {
            styleButton(getString(R.string.state_event_cancelled), R.color.vm_gray_bg, R.color.vm_gray_text, false);
            return;
        }

        String s = myReg == null ? null : myReg.status;
        if (Constants.REG_CONFIRMED.equals(s)) {
            styleButton(getString(R.string.state_confirmed), R.color.vm_lime, R.color.vm_ink, false);
        } else if (Constants.REG_PENDING.equals(s)) {
            styleButton(getString(R.string.state_pending), R.color.vm_blue, R.color.vm_white, false);
        } else if (Constants.REG_WAITLIST.equals(s)) {
            styleButton(getString(R.string.state_waitlist), R.color.vm_blue, R.color.vm_white, false);
        } else if (Constants.REG_REFUSED.equals(s)) {
            styleButton(getString(R.string.state_refused), R.color.vm_gray_bg, R.color.vm_gray_text, false);
        } else if (event.endAt.toDate().before(new Date())) {
            styleButton(getString(R.string.state_event_ended), R.color.vm_gray_bg, R.color.vm_gray_text, false);
        } else if (event.spotsLeft() > 0) {
            styleButton(getString(R.string.join_event), R.color.vm_pink, R.color.vm_white, true);
        } else {
            styleButton(getString(R.string.join_waitlist), R.color.vm_pink, R.color.vm_white, true);
        }
    }

    private void styleButton(String text, @ColorRes int bg, @ColorRes int fg, boolean enabled) {
        binding.btnJoin.setText(text);
        binding.btnJoin.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, bg)));
        binding.btnJoin.setTextColor(ColorStateList.valueOf(ContextCompat.getColor(this, fg)));
        binding.btnJoin.setEnabled(enabled);
    }

    // ---------- Join ----------

    private void join() {
        if (event == null) return;
        binding.btnJoin.setEnabled(false);

        regRepo.register(event, uid, userName, new EventRepository.Callback<String>() {
            @Override
            public void onSuccess(String status) {
                showJoinedDialog(Constants.REG_WAITLIST.equals(status));
            }

            @Override
            public void onError(String message) {
                toast(message);
                updateButton();
            }
        });
    }

    private void showJoinedDialog(boolean waitlist) {
        String message = waitlist
                ? getString(R.string.dialog_waitlist_message)
                : getString(R.string.dialog_joined_message, event.associationName);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_joined_title)
                .setMessage(message)
                .setPositiveButton(R.string.dialog_view_my_events, (d, w) -> {
                    Intent i = new Intent(this, MainParticipantActivity.class);
                    i.putExtra(MainParticipantActivity.EXTRA_OPEN_MY_EVENTS, true);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(i);
                    finish();
                })
                .setCancelable(true)
                .show();
    }

    /** Opens the place in Google Maps (no API key needed). Falls back to the browser. */
    private void openInMaps(Event e) {
        String query = Uri.encode(e.location == null ? "" : e.location);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + query)));
        } catch (ActivityNotFoundException first) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/maps/search/?api=1&query=" + query)));
            } catch (ActivityNotFoundException second) {
                toast(getString(R.string.err_generic, "No maps app or browser found"));
            }
        }
    }
    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}