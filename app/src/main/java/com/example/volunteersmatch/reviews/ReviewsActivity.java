package com.example.volunteersmatch.reviews;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.adapters.ReviewAdapter;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityReviewsBinding;
import com.example.volunteersmatch.models.Review;
import com.example.volunteersmatch.services.EventRepository;
import com.example.volunteersmatch.services.ReviewRepository;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Reviews received by a user (volunteer or association) with their average. */
public class ReviewsActivity extends AppCompatActivity {

    public static final String EXTRA_TARGET_ID = "target_id";
    public static final String EXTRA_TARGET_NAME = "target_name";

    private ActivityReviewsBinding binding;
    private final ReviewRepository repo = new ReviewRepository();
    private ListenerRegistration listener;
    private ReviewAdapter adapter;
    private String targetId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReviewsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        targetId = getIntent().getStringExtra(EXTRA_TARGET_ID);
        String name = getIntent().getStringExtra(EXTRA_TARGET_NAME);
        if (targetId == null) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.txtSubtitle.setText(getString(R.string.subtitle_reviews, name == null ? "" : name));

        adapter = new ReviewAdapter();
        binding.recycler.setLayoutManager(new LinearLayoutManager(this));
        binding.recycler.setAdapter(adapter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (targetId == null) return;
        listener = repo.listenReceivedBy(targetId, new EventRepository.Callback<List<Review>>() {
            @Override
            public void onSuccess(List<Review> list) {
                Collections.sort(list, (a, b) -> {
                    if (a.createdAt == null || b.createdAt == null) return 0;
                    return b.createdAt.compareTo(a.createdAt);
                });
                adapter.submit(list);

                if (list.isEmpty()) {
                    binding.txtEmpty.setVisibility(View.VISIBLE);
                    binding.cardAverage.setVisibility(View.GONE);
                    return;
                }
                double sum = 0;
                for (Review r : list) sum += r.rating;
                double avg = sum / list.size();

                binding.txtEmpty.setVisibility(View.GONE);
                binding.cardAverage.setVisibility(View.VISIBLE);
                binding.txtAverage.setText(String.format(Locale.ENGLISH, "%.1f ★", avg));
                binding.txtCount.setText(getResources().getQuantityString(
                        R.plurals.review_count, list.size(), list.size()));
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ReviewsActivity.this,
                        getString(R.string.err_generic, message), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }
}