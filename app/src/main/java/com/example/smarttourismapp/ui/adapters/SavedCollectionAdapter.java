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
import com.example.smarttourismapp.model.SavedCollection;

import java.util.List;

public class SavedCollectionAdapter extends RecyclerView.Adapter<SavedCollectionAdapter.ViewHolder> {

    public interface OnCollectionClickListener {
        void onCollectionClicked(SavedCollection collection);
    }

    private final List<SavedCollection> collections;
    private final OnCollectionClickListener listener;

    public SavedCollectionAdapter(List<SavedCollection> collections, OnCollectionClickListener listener) {
        this.collections = collections;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saved_collection, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SavedCollection item = collections.get(position);
        Context context = holder.itemView.getContext();

        String resolvedUrl = ApiClient.resolveMediaUrl(item.getImageUrl());
        if (resolvedUrl != null) {
            Glide.with(context)
                    .load(resolvedUrl)
                    .placeholder(R.drawable.bg_shimmer_image_placeholder)
                    .error(item.getImageResId())
                    .transition(DrawableTransitionOptions.withCrossFade(250))
                    .centerCrop()
                    .into(holder.ivCollectionCover);
        } else {
            holder.ivCollectionCover.setImageResource(item.getImageResId());
        }

        holder.tvCollectionTitle.setText(item.getTitle());
        holder.tvCollectionSubtitle.setText(item.getSubtitle());

        int count = item.getSpotCount();
        holder.tvSpotCount.setText(count == 1
                ? context.getString(R.string.saved_spot_single)
                : context.getString(R.string.saved_spots_format, count));

        holder.cardCollection.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCollectionClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return collections.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View cardCollection;
        final ImageView ivCollectionCover;
        final TextView tvSpotCount;
        final TextView tvCollectionTitle;
        final TextView tvCollectionSubtitle;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardCollection = itemView.findViewById(R.id.cardCollection);
            ivCollectionCover = itemView.findViewById(R.id.ivCollectionCover);
            tvSpotCount = itemView.findViewById(R.id.tvSpotCount);
            tvCollectionTitle = itemView.findViewById(R.id.tvCollectionTitle);
            tvCollectionSubtitle = itemView.findViewById(R.id.tvCollectionSubtitle);
        }
    }
}
