package com.example.volunteersmatch.participant.myevents;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.adapters.MyEventAdapter;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.databinding.FragmentMyEventsBinding;
import com.example.volunteersmatch.models.Registration;
import com.example.volunteersmatch.models.Review;
import com.example.volunteersmatch.participant.MainParticipantActivity;
import com.example.volunteersmatch.participant.certificates.CertificateGenerator;
import com.example.volunteersmatch.participant.details.EventDetailActivity;
import com.example.volunteersmatch.reviews.ReviewDialog;
import com.example.volunteersmatch.services.EventRepository;
import com.example.volunteersmatch.services.RegistrationRepository;
import com.example.volunteersmatch.services.ReviewRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class MyEventsFragment extends Fragment {

    private FragmentMyEventsBinding binding;
    private MyEventAdapter adapter;
    private final RegistrationRepository repo = new RegistrationRepository();
    private final ReviewRepository reviewRepo = new ReviewRepository();
    private ListenerRegistration listener;
    private ListenerRegistration reviewListener;
    private SessionManager session;

    private final List<Registration> all = new ArrayList<>();
    private final Map<String, Review> myReviews = new HashMap<>();
    private boolean showPast = false;

    // Certificate: the user picks where to save the PDF (works on every Android version, no permission).
    private Registration pendingCertificate;
    private final ActivityResultLauncher<String> createPdf = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/pdf"), this::onPdfDestination);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMyEventsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        session = new SessionManager(requireContext());

        adapter = new MyEventAdapter(new MyEventAdapter.Listener() {
            @Override
            public void onOpen(Registration r) {
                Intent i = new Intent(requireContext(), EventDetailActivity.class);
                i.putExtra(EventDetailActivity.EXTRA_EVENT_ID, r.eventId);
                startActivity(i);
            }

            @Override
            public void onCancel(Registration r) {
                confirmCancel(r);
            }

            @Override
            public void onViewOthers() {
                ((MainParticipantActivity) requireActivity()).openExplore();
            }

            @Override
            public void onCertificate(Registration r) {
                pendingCertificate = r;
                String safe = r.eventTitle == null ? "event" : r.eventTitle.replaceAll("[^A-Za-z0-9]+", "_");
                createPdf.launch("certificate_" + safe + ".pdf");
            }

            @Override
            public void onReview(Registration r) {
                openReview(r);
            }
        });
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);

        binding.toggleGroup.check(R.id.btn_upcoming);
        binding.toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            showPast = checkedId == R.id.btn_past;
            refresh();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        String uid = session.getUserId();

        listener = repo.listenMyRegistrations(uid, new EventRepository.Callback<List<Registration>>() {
            @Override
            public void onSuccess(List<Registration> list) {
                if (binding == null) return;
                all.clear();
                all.addAll(list);
                refresh();
            }

            @Override
            public void onError(String message) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), getString(R.string.err_generic, message), Toast.LENGTH_LONG).show();
                }
            }
        });

        reviewListener = reviewRepo.listenWrittenBy(uid, new EventRepository.Callback<List<Review>>() {
            @Override
            public void onSuccess(List<Review> list) {
                if (binding == null) return;
                myReviews.clear();
                for (Review rv : list) myReviews.put(rv.id, rv);
                adapter.setReviewedKeys(new HashSet<>(myReviews.keySet()));
            }

            @Override
            public void onError(String message) {}
        });
    }

    @Override
    public void onStop() {
        super.onStop();
        if (listener != null) {
            listener.remove();
            listener = null;
        }
        if (reviewListener != null) {
            reviewListener.remove();
            reviewListener = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void refresh() {
        if (binding == null) return;
        List<Registration> out = new ArrayList<>();
        double totalHours = 0;

        for (Registration r : all) {
            if (Constants.REG_CANCELLED.equals(r.status)) continue;
            if (r.eventStartAt == null || r.eventEndAt == null) continue;
            boolean past = RegistrationRepository.isPast(r);
            if (past == showPast) {
                out.add(r);
                if (past && Boolean.TRUE.equals(r.present)) totalHours += r.validatedHours;
            }
        }

        Collections.sort(out, (a, b) -> {
            int c = a.eventStartAt.compareTo(b.eventStartAt);
            return showPast ? -c : c;
        });

        adapter.submit(out, showPast);

        if (showPast) {
            binding.txtTotal.setVisibility(View.VISIBLE);
            binding.txtTotal.setText(getString(R.string.total_hours, EventUi.formatHours(totalHours)));
        } else {
            binding.txtTotal.setVisibility(View.GONE);
        }

        binding.txtEmpty.setText(showPast ? R.string.empty_past : R.string.empty_upcoming);
        binding.txtEmpty.setVisibility(out.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ---------- Review ----------

    private void openReview(Registration r) {
        final String id = ReviewRepository.reviewId(r.eventId, session.getUserId(), r.associationId);
        Review existing = myReviews.get(id);

        ReviewDialog.show(requireContext(),
                getString(R.string.review_title_association, r.associationName), existing,
                new ReviewDialog.Listener() {
                    @Override
                    public void onSave(int rating, String comment) {
                        Review rv = new Review();
                        rv.eventId = r.eventId;
                        rv.eventTitle = r.eventTitle;
                        rv.authorId = session.getUserId();
                        rv.authorName = session.getUserName();
                        rv.authorRole = Constants.ROLE_PARTICIPANT;
                        rv.targetId = r.associationId;
                        rv.targetName = r.associationName;
                        rv.targetRole = Constants.ROLE_ASSOCIATION;
                        rv.rating = rating;
                        rv.comment = comment;
                        reviewRepo.save(rv, callback(R.string.toast_review_saved));
                    }

                    @Override
                    public void onDelete() {
                        reviewRepo.delete(id, callback(R.string.toast_review_deleted));
                    }
                });
    }

    private EventRepository.Callback<Void> callback(@StringRes int successText) {
        return new EventRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), successText, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String message) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
                }
            }
        };
    }

    // ---------- Certificate ----------

    private void onPdfDestination(Uri uri) {
        Registration r = pendingCertificate;
        pendingCertificate = null;
        if (uri == null || r == null || getContext() == null) return;

        try (OutputStream out = requireContext().getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("Cannot open the file");
            CertificateGenerator.write(requireContext(), r, out);
        } catch (IOException | RuntimeException e) {
            Toast.makeText(getContext(), getString(R.string.err_certificate) + ": " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(getContext(), R.string.toast_certificate_saved, Toast.LENGTH_SHORT).show();

        Intent view = new Intent(Intent.ACTION_VIEW);
        view.setDataAndType(uri, "application/pdf");
        view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(view);
        } catch (ActivityNotFoundException ignored) {
            // No PDF viewer installed (common on emulators): the file is saved anyway.
        }
    }

    // ---------- Cancel ----------

    private void confirmCancel(Registration r) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_cant_make_it)
                .setMessage(getString(R.string.dialog_cancel_participation_msg, r.eventTitle))
                .setPositiveButton(R.string.dialog_keep_place, null)
                .setNegativeButton(R.string.dialog_yes_cancel_participation, (d, w) ->
                        repo.cancelParticipation(r, callback(R.string.toast_participation_cancelled)))
                .show();
    }
}