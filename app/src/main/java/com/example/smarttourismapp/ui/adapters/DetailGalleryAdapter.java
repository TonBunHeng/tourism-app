package com.example.smarttourismapp.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;

import java.util.Collections;
import java.util.List;

public class DetailGalleryAdapter extends RecyclerView.Adapter<DetailGalleryAdapter.ViewHolder> {

    private final List<Integer> imageResIds;
    private final List<String> imageUrls;
    @DrawableRes
    private final int fallbackResId;

    public DetailGalleryAdapter(@NonNull List<Integer> imageResIds) {
        this.imageResIds = imageResIds;
        this.imageUrls = Collections.emptyList();
        this.fallbackResId = imageResIds.isEmpty() ? R.drawable.img_angkor_wat : imageResIds.get(0);
    }

    public DetailGalleryAdapter(@NonNull List<String> imageUrls, @DrawableRes int fallbackResId) {
        this.imageUrls = imageUrls;
        this.imageResIds = Collections.emptyList();
        this.fallbackResId = fallbackResId;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_detail_gallery_slide, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        if (!imageUrls.isEmpty()) {
            String resolvedUrl = ApiClient.resolveMediaUrl(imageUrls.get(position));
            if (resolvedUrl != null) {
                Glide.with(holder.itemView.getContext())
                        .load(resolvedUrl)
                        .placeholder(R.drawable.bg_shimmer_image_placeholder)
                        .error(fallbackResId)
                        .transition(DrawableTransitionOptions.withCrossFade(250))
                        .centerCrop()
                        .into(holder.ivGallerySlide);
            } else {
                holder.ivGallerySlide.setImageResource(fallbackResId);
            }
        } else {
            @DrawableRes int resId = imageResIds.get(position);
            holder.ivGallerySlide.setImageResource(resId);
        }
    }

    @Override
    public int getItemCount() {
        return !imageUrls.isEmpty() ? imageUrls.size() : imageResIds.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivGallerySlide;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivGallerySlide = itemView.findViewById(R.id.ivGallerySlide);
        }
    }
}
