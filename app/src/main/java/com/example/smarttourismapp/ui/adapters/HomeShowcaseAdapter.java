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
import com.example.smarttourismapp.ui.traveller.base.UiKit;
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

        // Events-style card: pill, name, location, then "★ rating" and the price.
        holder.tvBadge.setText(item.badge);
        UiKit.stylePill(holder.tvBadge, UiKit.Tone.INFO);
        // INVISIBLE keeps every card in the row the same height.
        holder.tvBadge.setVisibility(item.badge.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        holder.tvTitle.setText(item.title);
        holder.tvLocation.setText(item.location);
        holder.tvRating.setText(item.rating > 0 ? String.format(Locale.US, "★ %.1f", item.rating) : "");
        holder.tvPrice.setText(item.priceLabel);
        holder.tvPrice.setVisibility(item.priceLabel.isEmpty() ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivImage;
        final TextView tvBadge;
        final TextView tvRating;
        final TextView tvLocation;
        final TextView tvTitle;
        final TextView tvPrice;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.ivShowcaseImage);
            tvBadge = itemView.findViewById(R.id.tvShowcaseBadge);
            tvRating = itemView.findViewById(R.id.tvShowcaseRating);
            tvLocation = itemView.findViewById(R.id.tvShowcaseLocation);
            tvTitle = itemView.findViewById(R.id.tvShowcaseTitle);
            tvPrice = itemView.findViewById(R.id.tvShowcasePrice);
        }
    }
}
