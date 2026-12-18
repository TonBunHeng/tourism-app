package com.example.smarttourismapp.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.model.SavedPlace;

import com.example.smarttourismapp.ui.traveller.base.UiKit;

import java.util.List;
import java.util.Locale;

public class SavedPlaceAdapter extends RecyclerView.Adapter<SavedPlaceAdapter.ViewHolder> {

    public interface OnSavedPlaceListener {
        void onPlaceClicked(SavedPlace place);
        void onHeartToggled(SavedPlace place, int position);

        /** Marks a server-synced favorite as visited / not visited. */
        default void onVisitedToggled(SavedPlace place, int position) {
        }
    }

    private final List<SavedPlace> places;
    private final OnSavedPlaceListener listener;

    public SavedPlaceAdapter(List<SavedPlace> places, OnSavedPlaceListener listener) {
        this.places = places;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saved_place, parent, false);
        // Rounded photo corners, like the Events cards.
        View imageFrame = view.findViewById(R.id.imageFrame);
        final float radius = 12 * parent.getResources().getDisplayMetrics().density;
        imageFrame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        imageFrame.setClipToOutline(true);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SavedPlace item = places.get(position);

        String resolvedUrl = ApiClient.resolveMediaUrl(item.getImageUrl());
        if (resolvedUrl != null) {
            Glide.with(holder.itemView.getContext())
                    .load(resolvedUrl)
                    .placeholder(R.drawable.bg_shimmer_image_placeholder)
                    .error(item.getImageResId())
                    .transition(DrawableTransitionOptions.withCrossFade(250))
                    .centerCrop()
                    .into(holder.ivPlaceImage);
        } else {
            holder.ivPlaceImage.setImageResource(item.getImageResId());
        }
        // Events-style card: category pill, name, location, "★ rating (reviews)" and the price.
        String category = titleCase(item.getBadgeLabel());
        holder.tvCategoryTag.setText(category);
        UiKit.stylePill(holder.tvCategoryTag, UiKit.Tone.INFO);
        holder.tvCategoryTag.setVisibility(category.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        holder.tvPlaceTitle.setText(item.getTitle());
        holder.tvPlaceLocation.setText(item.getLocation());
        holder.tvRating.setText(item.getRating() > 0
                ? String.format(Locale.US, "★ %.1f (%s)", item.getRating(), item.getReviewCount())
                : "");
        // A place's price is its entrance fee (as on the website), not a daily rate.
        holder.tvPrice.setText(item.getPrice() > 0
                ? String.format(Locale.US, "$%d", item.getPrice())
                : holder.itemView.getContext().getString(R.string.ix_free));

        holder.btnHeart.setImageResource(
                item.isSaved() ? R.drawable.ic_saved_heart_filled : R.drawable.ic_saved_heart_outline
        );

        holder.btnHeart.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
                return;
            }
            if (listener != null) {
                listener.onHeartToggled(item, pos);
            }
        });

        if (item.getFavoriteId() > 0) {
            holder.btnVisited.setVisibility(View.VISIBLE);
            holder.btnVisited.setText(item.isVisited()
                    ? R.string.saved_visited : R.string.saved_mark_visited);
            UiKit.stylePill(holder.btnVisited, item.isVisited() ? UiKit.Tone.SUCCESS : UiKit.Tone.NEUTRAL);
            holder.btnVisited.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onVisitedToggled(item, pos);
                }
            });
        } else {
            holder.btnVisited.setVisibility(View.GONE);
            holder.btnVisited.setOnClickListener(null);
        }

        View.OnClickListener openDetail = v -> {
            if (listener != null) {
                listener.onPlaceClicked(item);
            }
        };
        holder.itemView.setOnClickListener(openDetail);
    }

    /** "TEMPLE" or "eco tourism" -> "Temple" / "Eco Tourism", like the Events category pills. */
    @NonNull
    private static String titleCase(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String word : raw.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    @Override
    public int getItemCount() {
        return places.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivPlaceImage;
        final TextView tvPlaceTitle;
        final ImageButton btnHeart;
        final TextView tvPlaceLocation;
        final TextView btnVisited;
        final TextView tvRating;
        final TextView tvCategoryTag;
        final TextView tvPrice;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPlaceImage = itemView.findViewById(R.id.ivPlaceImage);
            tvPlaceTitle = itemView.findViewById(R.id.tvPlaceTitle);
            btnHeart = itemView.findViewById(R.id.btnHeart);
            tvPlaceLocation = itemView.findViewById(R.id.tvPlaceLocation);
            btnVisited = itemView.findViewById(R.id.btnVisited);
            tvRating = itemView.findViewById(R.id.tvRating);
            tvCategoryTag = itemView.findViewById(R.id.tvCategoryTag);
            tvPrice = itemView.findViewById(R.id.tvPrice);
        }
    }
}
