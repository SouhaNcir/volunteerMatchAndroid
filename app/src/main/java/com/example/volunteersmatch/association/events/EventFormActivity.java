package com.example.volunteersmatch.association.events;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityEventFormBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.services.EventRepository;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.Timestamp;

import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class EventFormActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "event_id";

    private ActivityEventFormBinding binding;
    private final EventRepository repo = new EventRepository();

    private String editEventId = null;
    private Event existing = null;

    private int year = -1, month, day;
    private int startH = -1, startM, endH = -1, endM;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEventFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.inputCategory.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, Constants.CATEGORIES));
        binding.inputDate.setOnClickListener(v -> pickDate());
        binding.inputStart.setOnClickListener(v -> pickTime(true));
        binding.inputEnd.setOnClickListener(v -> pickTime(false));
        binding.btnSubmit.setOnClickListener(v -> submit());

        editEventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (editEventId != null) {
            binding.txtLabel.setText(R.string.form_label_edit);
            binding.txtHeading.setText(R.string.form_title_edit);
            binding.btnSubmit.setText(R.string.save_changes);
            binding.btnSubmit.setEnabled(false);
            loadEvent();
        }
    }

    // ---------- Edit mode ----------

    private void loadEvent() {
        repo.getEvent(editEventId, new EventRepository.Callback<Event>() {
            @Override
            public void onSuccess(Event e) {
                existing = e;
                binding.inputTitle.setText(e.title);
                binding.inputDescription.setText(e.description);
                binding.inputCategory.setText(e.category, false);
                binding.inputLocation.setText(e.location);
                binding.inputPlaces.setText(String.valueOf(e.places));

                Calendar c = Calendar.getInstance();
                c.setTime(e.startAt.toDate());
                year = c.get(Calendar.YEAR);
                month = c.get(Calendar.MONTH);
                day = c.get(Calendar.DAY_OF_MONTH);
                startH = c.get(Calendar.HOUR_OF_DAY);
                startM = c.get(Calendar.MINUTE);
                c.setTime(e.endAt.toDate());
                endH = c.get(Calendar.HOUR_OF_DAY);
                endM = c.get(Calendar.MINUTE);

                refreshPickers();
                binding.btnSubmit.setEnabled(true);
            }

            @Override
            public void onError(String message) {
                toast(getString(R.string.err_generic, message));
                finish();
            }
        });
    }

    // ---------- Pickers ----------

    private void pickDate() {
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.now())
                .build();
        MaterialDatePicker.Builder<Long> builder = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.pick_date_title)
                .setCalendarConstraints(constraints);
        if (year >= 0) {
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.clear();
            utc.set(year, month, day);
            builder.setSelection(utc.getTimeInMillis());
        }
        MaterialDatePicker<Long> picker = builder.build();
        picker.addOnPositiveButtonClickListener(selection -> {
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.setTimeInMillis(selection);
            year = utc.get(Calendar.YEAR);
            month = utc.get(Calendar.MONTH);
            day = utc.get(Calendar.DAY_OF_MONTH);
            refreshPickers();
        });
        picker.show(getSupportFragmentManager(), "date");
    }

    private void pickTime(boolean isStart) {
        int h = isStart ? (startH >= 0 ? startH : 9) : (endH >= 0 ? endH : 12);
        int m = isStart ? (startH >= 0 ? startM : 0) : (endH >= 0 ? endM : 0);

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(h)
                .setMinute(m)
                .setTitleText(isStart ? R.string.pick_start_title : R.string.pick_end_title)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            if (isStart) {
                startH = picker.getHour();
                startM = picker.getMinute();
            } else {
                endH = picker.getHour();
                endM = picker.getMinute();
            }
            refreshPickers();
        });
        picker.show(getSupportFragmentManager(), "time");
    }

    private void refreshPickers() {
        if (year >= 0) {
            Calendar c = Calendar.getInstance();
            c.set(year, month, day, 12, 0, 0);
            binding.inputDate.setText(DateUtils.fullDate(new Timestamp(c.getTime())));
        }
        if (startH >= 0) {
            binding.inputStart.setText(String.format(Locale.ENGLISH, "%02d:%02d", startH, startM));
        }
        if (endH >= 0) {
            binding.inputEnd.setText(String.format(Locale.ENGLISH, "%02d:%02d", endH, endM));
        }
        if (startH >= 0 && endH >= 0) {
            int minutes = (endH * 60 + endM) - (startH * 60 + startM);
            if (minutes > 0) {
                binding.txtDuration.setText(getString(R.string.duration_format,
                        EventUi.formatHours(minutes / 60.0)));
                binding.txtDuration.setVisibility(android.view.View.VISIBLE);
                return;
            }
        }
        binding.txtDuration.setVisibility(android.view.View.GONE);
    }

    private Timestamp buildTimestamp(int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.set(year, month, day, hour, minute, 0);
        c.set(Calendar.MILLISECOND, 0);
        return new Timestamp(c.getTime());
    }

    // ---------- Submit ----------

    private void submit() {
        String title = binding.inputTitle.getText().toString().trim();
        String description = binding.inputDescription.getText().toString().trim();
        String category = binding.inputCategory.getText().toString().trim();
        String location = binding.inputLocation.getText().toString().trim();
        int places = parseInt(binding.inputPlaces.getText().toString().trim());

        if (title.isEmpty()) { toast(R.string.err_title); return; }
        if (category.isEmpty()) { toast(R.string.err_category); return; }
        if (year < 0) { toast(R.string.err_date); return; }
        if (startH < 0) { toast(R.string.err_start); return; }
        if (endH < 0) { toast(R.string.err_end); return; }

        Timestamp startAt = buildTimestamp(startH, startM);
        Timestamp endAt = buildTimestamp(endH, endM);

        if (!endAt.toDate().after(startAt.toDate())) { toast(R.string.err_end_before); return; }
        if (editEventId == null && startAt.toDate().before(new Date())) { toast(R.string.err_past); return; }
        if (location.isEmpty()) { toast(R.string.err_location); return; }
        if (places < 1) { toast(R.string.err_places); return; }
        if (existing != null && places < existing.confirmedCount) {
            toast(getString(R.string.err_places_min, existing.confirmedCount));
            return;
        }

        double duration = DateUtils.hoursBetween(startAt, endAt);
        binding.btnSubmit.setEnabled(false);

        if (editEventId == null) {
            SessionManager session = new SessionManager(this);
            Event e = new Event();
            e.title = title;
            e.description = description;
            e.category = category;
            e.location = location;
            e.startAt = startAt;
            e.endAt = endAt;
            e.durationHours = duration;
            e.places = places;
            e.confirmedCount = 0;
            e.associationId = session.getUserId();
            e.associationName = session.getUserName();
            e.status = Constants.EVENT_ACTIVE;

            repo.createEvent(e, new EventRepository.Callback<String>() {
                @Override
                public void onSuccess(String id) {
                    toast(R.string.toast_event_published);
                    finish();
                }

                @Override
                public void onError(String message) {
                    binding.btnSubmit.setEnabled(true);
                    toast(getString(R.string.err_generic, message));
                }
            });
        } else {
            Map<String, Object> fields = new HashMap<>();
            fields.put("title", title);
            fields.put("description", description);
            fields.put("category", category);
            fields.put("location", location);
            fields.put("startAt", startAt);
            fields.put("endAt", endAt);
            fields.put("durationHours", duration);
            fields.put("places", places);

            repo.updateEvent(editEventId, fields, new EventRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    toast(R.string.toast_event_updated);
                    finish();
                }

                @Override
                public void onError(String message) {
                    binding.btnSubmit.setEnabled(true);
                    toast(getString(R.string.err_generic, message));
                }
            });
        }
    }

    private int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void toast(@StringRes int res) {
        Toast.makeText(this, res, Toast.LENGTH_SHORT).show();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}