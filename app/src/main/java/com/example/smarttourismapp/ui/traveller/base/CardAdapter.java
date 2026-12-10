package com.example.smarttourismapp.ui.traveller.base;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;

import java.util.ArrayList;
import java.util.List;

public class CardAdapter extends RecyclerView.Adapter<CardAdapter.Holder> {

    public interface OnItemClick {
        void onClick(@NonNull CardItem item);
    }

    private final List<CardItem> items = new ArrayList<>();
    private final OnItemClick onClick;

    public CardAdapter(@NonNull OnItemClick onClick) {
        this.onClick = onClick;
    }

    public void setItems(@NonNull List<CardItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public void addItems(@NonNull List<CardItem> more) {
        int start = items.size();
        items.addAll(more);
        notifyItemRangeInserted(start, more.size());
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_parity_card, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        CardItem item = items.get(position);
        h.title.setText(item.title);
        bindOptional(h.subtitle, item.subtitle);
        bindOptional(h.meta, item.meta);
        bindMetaIcon(h.meta, item.metaIcon);
        bindOptional(h.value, item.value);
        if (item.meta.isEmpty() && !item.value.isEmpty()) {
            // Keep the weighted meta slot so the value stays right-aligned.
            h.meta.setVisibility(View.INVISIBLE);
        }

        if (item.badge.isEmpty()) {
            h.badge.setVisibility(View.GONE);
        } else {
            h.badge.setText(item.badge);
            UiKit.stylePill(h.badge, item.badgeTone);
            h.badge.setVisibility(View.VISIBLE);
        }

        if (item.showImage) {
            h.image.setVisibility(View.VISIBLE);
            UiKit.loadImage(h.image, item.imageUrl);
        } else {
            h.image.setVisibility(View.GONE);
        }
        h.itemView.setOnClickListener(v -> onClick.onClick(item));
    }

    /** Recycled views reset to no icon when the item has none. */
    private static void bindMetaIcon(TextView tv, int icon) {
        android.graphics.drawable.Drawable d = null;
        if (icon != 0) {
            d = androidx.core.content.ContextCompat.getDrawable(tv.getContext(), icon);
            if (d != null) {
                d = d.mutate();
                int size = UiKit.dp(tv.getContext(), 14);
                d.setBounds(0, 0, size, size);
                d.setTint(tv.getCurrentTextColor());
            }
        }
        tv.setCompoundDrawablesRelative(d, null, null, null);
        tv.setCompoundDrawablePadding(d == null ? 0 : UiKit.dp(tv.getContext(), 5));
    }

    private static void bindOptional(TextView tv, String text) {
        tv.setText(text);
        tv.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView badge;
        final TextView title;
        final TextView subtitle;
        final TextView meta;
        final TextView value;

        Holder(@NonNull View v) {
            super(v);
            image = v.findViewById(R.id.ivImage);
            badge = v.findViewById(R.id.tvBadge);
            title = v.findViewById(R.id.tvTitle);
            subtitle = v.findViewById(R.id.tvSubtitle);
            meta = v.findViewById(R.id.tvMeta);
            value = v.findViewById(R.id.tvValue);
        }
    }
}
