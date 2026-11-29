package com.example.volunteersmatch.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.databinding.ItemReviewBinding;
import com.example.volunteersmatch.models.Review;

import java.util.ArrayList;
import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.VH> {

    private final List<Review> items = new ArrayList<>();

    public void submit(List<Review> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    public static String stars(int rating) {
        StringBuilder s = new StringBuilder();
        for (int i = 1; i <= 5; i++) s.append(i <= rating ? "★" : "☆");
        return s.toString();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemReviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Review r = items.get(position);
        ItemReviewBinding b = holder.binding;

        b.txtStars.setText(stars(r.rating));
        b.txtAuthor.setText(b.getRoot().getContext().getString(
                R.string.review_item_meta, r.authorName, r.eventTitle));
        if (r.comment == null || r.comment.isEmpty()) {
            b.txtComment.setVisibility(android.view.View.GONE);
        } else {
            b.txtComment.setVisibility(android.view.View.VISIBLE);
            b.txtComment.setText(r.comment);
        }
        b.txtDate.setText(r.createdAt == null ? "" : DateUtils.dayMonth(r.createdAt));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemReviewBinding binding;

        VH(ItemReviewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}