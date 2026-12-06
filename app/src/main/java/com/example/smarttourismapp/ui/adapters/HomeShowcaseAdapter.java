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

import java.util.List;
import java.util.Locale;

public class HomeShowcaseAdapter extends RecyclerView.Adapter<HomeShowcaseAdapter.ViewHolder> {

    public static final class ShowcaseItem {
        public final long id;
        public final String title;
        public final String location;
        public final String subtitle;
        public final String badge;
        public final double rating;
        public final String priceLabel;
        public final String actionLabel;
        public final String imageUrl;

        public ShowcaseItem(
                long id,
                @NonNull String title,
                @NonNull String location,
                @NonNull String subtitle,
                @NonNull String badge,
                double rating,
                @NonNull String priceLabel,
                @NonNull String actionLabel,
                @NonNull String imageUrl
        ) {
            this.id = id;
            this.title = title;
            this.location = location;
            this.subtitle = subtitle;
            this.badge = badge;
            this.rating = rating;
            this.priceLabel = priceLabel;
            this.actionLabel = actionLabel;
            this.imageUrl = imageUrl;
        }
    }

    public interface OnItemClickListener {
        void onItemClick(@NonNull ShowcaseItem item);
    }

    private final List<ShowcaseItem> items;
    private final OnItemClickListener listener;

    public HomeShowcaseAdapter(
            @NonNull List<ShowcaseItem> items,
            @NonNull OnItemClickListener listener
    ) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_home_showcase_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ShowcaseItem item = items.get(position);
        Context context = holder.itemView.getContext();

        String resolvedUrl = ApiClient.resolveMediaUrl(item.imageUrl);
        if (resolvedUrl != null) {
            Glide.with(context)
                    .load(resolvedUrl)
                    .placeholder(R.drawable.bg_shimmer_image_placeholder)
                    .error(R.drawable.img_angkor_wat)
                    .transition(DrawableTransitionOptions.withCrossFade(250))
                    .centerCrop()
                    .into(holder.ivImage);
        } else {
            holder.ivImage.setImageResource(R.drawable.img_angkor_wat);
        }

        if (item.badge.isEmpty()) {
            holder.tvBadge.setVisibility(View.GONE);
        } else {
            holder.tvBadge.setVisibility(View.VISIBLE);
            holder.tvBadge.setText(item.badge);
        }

        if (item.rating > 0) {
            holder.layoutRating.setVisibility(View.VISIBLE);
            holder.tvRating.setText(String.format(Locale.US, "%.1f", item.rating));
        } else {
            holder.layoutRating.setVisibility(View.GONE);
        }

        holder.tvLocation.setText(item.location);
        holder.tvTitle.setText(item.title);
        holder.tvSubtitle.setText(item.subtitle);
        holder.tvPrice.setText(item.priceLabel);
        holder.btnAction.setText(item.actionLabel);

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivImage;
        final TextView tvBadge;
        final View layoutRating;
        final TextView tvRating;
        final TextView tvLocation;
        final TextView tvTitle;
        final TextView tvSubtitle;
        final TextView tvPrice;
        final TextView btnAction;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.ivShowcaseImage);
            tvBadge = itemView.findViewById(R.id.tvShowcaseBadge);
            layoutRating = itemView.findViewById(R.id.layoutShowcaseRating);
            tvRating = itemView.findViewById(R.id.tvShowcaseRating);
            tvLocation = itemView.findViewById(R.id.tvShowcaseLocation);
            tvTitle = itemView.findViewById(R.id.tvShowcaseTitle);
            tvSubtitle = itemView.findViewById(R.id.tvShowcaseSubtitle);
            tvPrice = itemView.findViewById(R.id.tvShowcasePrice);
            btnAction = itemView.findViewById(R.id.btnShowcaseAction);
        }
    }
}
