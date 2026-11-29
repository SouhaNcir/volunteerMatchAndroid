package com.example.volunteermatch.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.models.Event;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class EventAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    // Les trois présentations possibles d'un événement
    public static final int TYPE_CARD = 0;     // grande carte (accueil)
    public static final int TYPE_ROW = 1;      // petite ligne (accueil)
    public static final int TYPE_EXPLORE = 2;  // ligne détaillée (Explore)

    // Interface : permet à l'Activity de réagir à un clic
    public interface OnEventClickListener {
        void onEventClick(Event event);
    }

    private final int layoutType;
    private final OnEventClickListener listener;
    private final List<Event> events = new ArrayList<>();

    public EventAdapter(int layoutType, OnEventClickListener listener) {
        this.layoutType = layoutType;
        this.listener = listener;
    }

    // Remplace la liste affichée et rafraîchit l'écran
    public void setEvents(List<Event> newEvents) {
        events.clear();
        if (newEvents != null) {
            events.addAll(newEvents);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return layoutType;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_CARD) {
            return new CardViewHolder(inflater.inflate(R.layout.item_event_card, parent, false));
        } else if (viewType == TYPE_ROW) {
            return new RowViewHolder(inflater.inflate(R.layout.item_event_row, parent, false));
        } else {
            return new ExploreViewHolder(inflater.inflate(R.layout.item_event_explore, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Event event = events.get(position);

        if (holder instanceof CardViewHolder) {
            ((CardViewHolder) holder).bind(event);
        } else if (holder instanceof RowViewHolder) {
            ((RowViewHolder) holder).bind(event);
        } else if (holder instanceof ExploreViewHolder) {
            ((ExploreViewHolder) holder).bind(event);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEventClick(event);
            }
        });
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    // ======================= OUTILS INTERNES =======================

    // Texte vide si la valeur est absente
    private static String text(String value) {
        return value == null ? "" : value;
    }

    // Exemple de rendu : "Sat, 21 Nov"
    private static String formatDay(Date date) {
        if (date == null) return "";
        return new SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(date);
    }

    // Exemple de rendu : "21 Nov"
    private static String formatShortDay(Date date) {
        if (date == null) return "";
        return new SimpleDateFormat("d MMM", Locale.ENGLISH).format(date);
    }

    // Charge une image depuis une URL, ou la vide s'il n'y en a pas
    private static void loadImage(ImageView imageView, String url) {
        if (url == null || url.isEmpty()) {
            Glide.with(imageView).clear(imageView);
            imageView.setImageDrawable(null);
        } else {
            Glide.with(imageView).load(url).centerCrop().into(imageView);
        }
    }

    // ======================= VIEWHOLDER 1 : grande carte =======================

    static class CardViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivEventImage;
        private final TextView tvEventTitle, tvEventOrg, tvEventDate, tvEventLocation, tvEventSpots;

        CardViewHolder(@NonNull View itemView) {
            super(itemView);
            ivEventImage = itemView.findViewById(R.id.ivEventImage);
            tvEventTitle = itemView.findViewById(R.id.tvEventTitle);
            tvEventOrg = itemView.findViewById(R.id.tvEventOrg);
            tvEventDate = itemView.findViewById(R.id.tvEventDate);
            tvEventLocation = itemView.findViewById(R.id.tvEventLocation);
            tvEventSpots = itemView.findViewById(R.id.tvEventSpots);
        }

        void bind(Event e) {
            loadImage(ivEventImage, e.getImageUrl());
            tvEventTitle.setText(text(e.getTitre()));
            tvEventOrg.setText(itemView.getContext().getString(
                    R.string.event_org_category_format,
                    text(e.getAssociationNom()), text(e.getCategorie())));
            tvEventDate.setText(itemView.getContext().getString(
                    R.string.event_card_date_format,
                    formatDay(e.getDate()), text(e.getHeureDebut()), text(e.getHeureFin())));
            tvEventLocation.setText(text(e.getLieu()));
            tvEventSpots.setText(itemView.getContext().getString(
                    R.string.event_spots_hours_format,
                    e.getPlacesRestantes(), e.getHeuresBenevolat()));
        }
    }

    // ======================= VIEWHOLDER 2 : petite ligne =======================

    static class RowViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivRowImage;
        private final TextView tvRowTitle, tvRowSubtitle;

        RowViewHolder(@NonNull View itemView) {
            super(itemView);
            ivRowImage = itemView.findViewById(R.id.ivRowImage);
            tvRowTitle = itemView.findViewById(R.id.tvRowTitle);
            tvRowSubtitle = itemView.findViewById(R.id.tvRowSubtitle);
        }

        void bind(Event e) {
            loadImage(ivRowImage, e.getImageUrl());
            tvRowTitle.setText(text(e.getTitre()));
            tvRowSubtitle.setText(itemView.getContext().getString(
                    R.string.event_row_subtitle_format,
                    text(e.getAssociationNom()), formatShortDay(e.getDate()), text(e.getLieu())));
        }
    }

    // ======================= VIEWHOLDER 3 : ligne d'Explore =======================

    static class ExploreViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivExploreImage;
        private final TextView tvExploreTitle, tvExploreOrg, tvExploreDate,
                tvExploreLocation, tvExploreCategory, tvExploreSpots;

        ExploreViewHolder(@NonNull View itemView) {
            super(itemView);
            ivExploreImage = itemView.findViewById(R.id.ivExploreImage);
            tvExploreTitle = itemView.findViewById(R.id.tvExploreTitle);
            tvExploreOrg = itemView.findViewById(R.id.tvExploreOrg);
            tvExploreDate = itemView.findViewById(R.id.tvExploreDate);
            tvExploreLocation = itemView.findViewById(R.id.tvExploreLocation);
            tvExploreCategory = itemView.findViewById(R.id.tvExploreCategory);
            tvExploreSpots = itemView.findViewById(R.id.tvExploreSpots);
        }

        void bind(Event e) {
            loadImage(ivExploreImage, e.getImageUrl());
            tvExploreTitle.setText(text(e.getTitre()));
            tvExploreOrg.setText(text(e.getAssociationNom()));
            tvExploreDate.setText(itemView.getContext().getString(
                    R.string.event_card_date_format,
                    formatDay(e.getDate()), text(e.getHeureDebut()), text(e.getHeureFin())));
            tvExploreLocation.setText(text(e.getLieu()));
            tvExploreCategory.setText(text(e.getCategorie()));
            tvExploreSpots.setText(itemView.getContext().getString(
                    R.string.event_spots_left_format, e.getPlacesRestantes()));
        }
    }
}