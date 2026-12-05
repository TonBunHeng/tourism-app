package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.model.Destination;

import java.util.List;
import java.util.Locale;

/**
 * Horizontal "Must-Try Food" row on the traveller home screen, backed by real places from the
 * food category of the travel API.
 */
public class FoodHighlightAdapter extends RecyclerView.Adapter<FoodHighlightAdapter.ViewHolder> {

    public interface OnFoodActionListener {
        void onFoodClicked(Destination food);

        void onDirectionsClicked(Destination food);
    }

    private final List<Destination> foods;
    private final OnFoodActionListener listener;

    public FoodHighlightAdapter(List<Destination> foods, OnFoodActionListener listener) {
        this.foods = foods;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_home_food_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Destination item = foods.get(position);
        Context context = holder.itemView.getContext();

        String resolvedUrl = ApiClient.resolveMediaUrl(item.getImageUrl());
        if (resolvedUrl != null) {
            Glide.with(context)
                    .load(resolvedUrl)
                    .placeholder(R.drawable.bg_shimmer_image_placeholder)
                    .error(item.getImageResId())
                    .transition(DrawableTransitionOptions.withCrossFade(250))
                    .centerCrop()
                    .into(holder.ivFoodImage);
        } else {
            holder.ivFoodImage.setImageResource(item.getImageResId());
        }

        // The badge doubles as the "best time to visit" chip for food spots.
        String badge = item.getBestTime();
        if (badge != null && !badge.trim().isEmpty()) {
            holder.tvFoodBadge.setText(badge);
            holder.tvFoodBadge.setVisibility(View.VISIBLE);
        } else {
            holder.tvFoodBadge.setVisibility(View.GONE);
        }

        holder.tvFoodLocation.setText(resolveLocation(item));
        holder.tvFoodTitle.setText(item.getTitle());
        holder.tvFoodRating.setText(String.format(Locale.US, "%.1f", item.getRating()));
        holder.tvFoodPrice.setText(resolvePriceLabel(item));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onFoodClicked(item);
            }
        });
        holder.btnFoodDirections.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDirectionsClicked(item);
            }
        });
    }

    private String resolveLocation(@NonNull Destination item) {
        if (item.getProvince() != null && !item.getProvince().trim().isEmpty()) {
            return item.getProvince();
        }
        if (item.getRawCategoryName() != null && !item.getRawCategoryName().trim().isEmpty()) {
            return item.getRawCategoryName();
        }
        return item.getTitle();
    }

    private String resolvePriceLabel(@NonNull Destination item) {
        if (item.getPriceLabel() != null && !item.getPriceLabel().trim().isEmpty()) {
            return item.getPriceLabel();
        }
        return item.getPricePerDay() > 0
                ? String.format(Locale.US, "$%d", item.getPricePerDay())
                : "";
    }

    @Override
    public int getItemCount() {
        return foods.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivFoodImage;
        final TextView tvFoodBadge;
        final TextView tvFoodLocation;
        final TextView tvFoodTitle;
        final TextView tvFoodRating;
        final TextView tvFoodPrice;
        final TextView btnFoodDirections;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivFoodImage = itemView.findViewById(R.id.ivFoodImage);
            tvFoodBadge = itemView.findViewById(R.id.tvFoodBadge);
            tvFoodLocation = itemView.findViewById(R.id.tvFoodLocation);
            tvFoodTitle = itemView.findViewById(R.id.tvFoodTitle);
            tvFoodRating = itemView.findViewById(R.id.tvFoodRating);
            tvFoodPrice = itemView.findViewById(R.id.tvFoodPrice);
            btnFoodDirections = itemView.findViewById(R.id.btnFoodDirections);
        }
    }
}
