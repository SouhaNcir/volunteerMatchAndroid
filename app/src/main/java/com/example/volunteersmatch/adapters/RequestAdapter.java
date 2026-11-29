package com.example.volunteersmatch.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.databinding.ItemRequestBinding;
import com.example.volunteersmatch.models.Registration;
import com.example.volunteersmatch.services.ReviewRepository;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.VH> {

    public interface Listener {
        void onAccept(Registration r);
        void onReject(Registration r);
        void onAttendance(Registration r, boolean present);
        void onReview(Registration r);
    }

    private final List<Registration> items = new ArrayList<>();
    private final Listener listener;
    private Set<String> reviewedKeys = new HashSet<>();
    private boolean full = false;

    public RequestAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Registration> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    public void setReviewedKeys(Set<String> keys) {
        this.reviewedKeys = keys;
        notifyDataSetChanged();
    }

    /** When the event has no place left, Accept / Promote are disabled. Call before submit(). */
    public void setFull(boolean full) {
        this.full = full;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemRequestBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Registration r = items.get(position);
        ItemRequestBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        String name = r.participantName == null ? "" : r.participantName.trim();
        b.txtAvatar.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ENGLISH));
        b.txtName.setText(name);

        boolean pending = Constants.REG_PENDING.equals(r.status);
        boolean waitlist = Constants.REG_WAITLIST.equals(r.status);
        boolean confirmed = Constants.REG_CONFIRMED.equals(r.status);

        b.layoutActions.setVisibility(pending || waitlist ? View.VISIBLE : View.GONE);
        b.layoutAttendance.setVisibility(confirmed ? View.VISIBLE : View.GONE);
        b.txtHours.setVisibility(View.GONE);
        b.txtReview.setVisibility(View.GONE);
        b.txtReview.setOnClickListener(null);

        if (pending) {
            b.txtStatus.setText(R.string.badge_pending);
            b.txtStatus.setTextColor(ContextCompat.getColor(ctx, R.color.vm_pink));
            b.btnAccept.setText(R.string.btn_accept);
        } else if (waitlist) {
            b.txtStatus.setText(R.string.badge_waitlist);
            b.txtStatus.setTextColor(ContextCompat.getColor(ctx, R.color.vm_blue));
            b.btnAccept.setText(R.string.btn_promote);
        } else {
            b.txtStatus.setText(R.string.badge_confirmed);
            b.txtStatus.setTextColor(ContextCompat.getColor(ctx, R.color.vm_blue));
        }

        // No place left: Accept / Promote cannot be used.
        boolean blocked = (pending || waitlist) && full;
        b.btnAccept.setEnabled(!blocked);
        b.btnAccept.setAlpha(blocked ? 0.5f : 1f);
        if (blocked) b.btnAccept.setText(R.string.btn_event_full);

        b.btnAccept.setOnClickListener(v -> listener.onAccept(r));
        b.btnReject.setOnClickListener(v -> listener.onReject(r));

        if (confirmed) {
            boolean ended = r.eventEndAt != null && r.eventEndAt.toDate().before(new Date());
            boolean canMark = Constants.ALLOW_ATTENDANCE_ANYTIME || ended;

            tint(ctx, b.btnPresent, Boolean.TRUE.equals(r.present) ? R.color.vm_lime : R.color.vm_gray_bg, R.color.vm_ink);
            tint(ctx, b.btnAbsent, Boolean.FALSE.equals(r.present) ? R.color.vm_pink_light : R.color.vm_gray_bg,
                    Boolean.FALSE.equals(r.present) ? R.color.vm_pink : R.color.vm_ink);

            b.btnPresent.setEnabled(canMark);
            b.btnAbsent.setEnabled(canMark);
            b.layoutAttendance.setAlpha(canMark ? 1f : 0.5f);
            b.btnPresent.setOnClickListener(v -> listener.onAttendance(r, true));
            b.btnAbsent.setOnClickListener(v -> listener.onAttendance(r, false));

            if (Boolean.TRUE.equals(r.present)) {
                b.txtHours.setVisibility(View.VISIBLE);
                b.txtHours.setTextColor(ContextCompat.getColor(ctx, R.color.vm_blue));
                b.txtHours.setText(ctx.getString(R.string.hours_validated, EventUi.formatHours(r.validatedHours)));

                boolean reviewed = reviewedKeys.contains(
                        ReviewRepository.reviewId(r.eventId, r.associationId, r.participantId));
                b.txtReview.setVisibility(View.VISIBLE);
                b.txtReview.setText(reviewed ? R.string.edit_review : R.string.rate_volunteer);
                b.txtReview.setOnClickListener(v -> listener.onReview(r));
            } else if (!canMark) {
                b.txtHours.setVisibility(View.VISIBLE);
                b.txtHours.setTextColor(ContextCompat.getColor(ctx, R.color.vm_gray_text));
                b.txtHours.setText(R.string.attendance_locked);
            }
        }
    }

    private void tint(Context ctx, MaterialButton button, @ColorRes int bg, @ColorRes int fg) {
        button.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
        button.setTextColor(ContextCompat.getColor(ctx, fg));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemRequestBinding binding;

        VH(ItemRequestBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}