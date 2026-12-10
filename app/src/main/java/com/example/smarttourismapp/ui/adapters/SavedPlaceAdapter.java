package com.example.smarttourismapp.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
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
        holder.tvBadgeLabel.setText(item.getBadgeLabel());
        holder.tvPlaceTitle.setText(item.getTitle());
        holder.tvPlaceLocation.setText(item.getLocation());
        holder.tvRating.setText(String.format(Locale.US, "%.1f", item.getRating()));
        holder.tvReviewCount.setText(String.format(Locale.US, "(%s)", item.getReviewCount()));
        holder.tvCategoryTag.setText(item.getTagLabel());
        // A place's price is its entrance fee (as on the website), not a daily rate.
        holder.tvPrice.setText(item.getPrice() > 0
                ? String.format(Locale.US, "$%d", item.getPrice())
                : holder.itemView.getContext().getString(R.string.ix_free));
        holder.tvPriceUnit.setText(R.string.ix_entry_fee);
        holder.tvPriceUnit.setVisibility(item.getPrice() > 0 ? View.VISIBLE : View.GONE);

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
        holder.btnDetails.setOnClickListener(openDetail);
    }

    @Override
    public int getItemCount() {
        return places.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivPlaceImage;
        final TextView tvBadgeLabel;
        final TextView tvPlaceTitle;
        final ImageButton btnHeart;
        final TextView tvPlaceLocation;
        final TextView btnVisited;
        final TextView tvRating;
        final TextView tvReviewCount;
        final TextView tvCategoryTag;
        final TextView tvPrice;
        final TextView tvPriceUnit;
        final LinearLayout btnDetails;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPlaceImage = itemView.findViewById(R.id.ivPlaceImage);
            tvBadgeLabel = itemView.findViewById(R.id.tvBadgeLabel);
            tvPlaceTitle = itemView.findViewById(R.id.tvPlaceTitle);
            btnHeart = itemView.findViewById(R.id.btnHeart);
            tvPlaceLocation = itemView.findViewById(R.id.tvPlaceLocation);
            btnVisited = itemView.findViewById(R.id.btnVisited);
            tvRating = itemView.findViewById(R.id.tvRating);
            tvReviewCount = itemView.findViewById(R.id.tvReviewCount);
            tvCategoryTag = itemView.findViewById(R.id.tvCategoryTag);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvPriceUnit = itemView.findViewById(R.id.tvPriceUnit);
            btnDetails = itemView.findViewById(R.id.btnDetails);
        }
    }
}
