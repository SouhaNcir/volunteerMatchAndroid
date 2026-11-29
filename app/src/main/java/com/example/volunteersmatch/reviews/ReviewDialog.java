package com.example.volunteersmatch.reviews;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.databinding.DialogReviewBinding;
import com.example.volunteersmatch.models.Review;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Rating (1-5) + optional comment. Pass the existing review to edit or delete it. */
public final class ReviewDialog {
    private ReviewDialog() {}

    public interface Listener {
        void onSave(int rating, String comment);
        void onDelete();
    }

    public static void show(Context ctx, String title, Review existing, Listener listener) {
        DialogReviewBinding b = DialogReviewBinding.inflate(LayoutInflater.from(ctx));
        if (existing != null) {
            b.ratingBar.setRating(existing.rating);
            b.inputComment.setText(existing.comment);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(ctx)
                .setTitle(title)
                .setView(b.getRoot())
                .setPositiveButton(R.string.review_save, null)
                .setNegativeButton(R.string.review_cancel, null);
        if (existing != null) {
            builder.setNeutralButton(R.string.review_delete, (d, w) -> listener.onDelete());
        }

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(x ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    int rating = Math.round(b.ratingBar.getRating());
                    if (rating < 1) {
                        Toast.makeText(ctx, R.string.review_pick_rating, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String comment = b.inputComment.getText() == null
                            ? "" : b.inputComment.getText().toString().trim();
                    listener.onSave(rating, comment);
                    dialog.dismiss();
                }));
        dialog.show();
    }
}