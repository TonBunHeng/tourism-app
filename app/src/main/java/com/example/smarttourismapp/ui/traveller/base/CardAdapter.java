package com.example.smarttourismapp.ui.traveller.base;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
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
        bindMetaIcon(h.meta, item.metaIcon, item.accentColor);
        bindOptional(h.value, item.value);
        if (item.meta.length() == 0 && !item.value.isEmpty()) {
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

        boolean hasImage = item.imageUrl != null && !item.imageUrl.isEmpty();
        // Recycled rows get the default look back before anything else is applied.
        h.image.setBackgroundResource(R.drawable.bg_shimmer_image_placeholder);
        h.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (item.accentColor != 0 && !hasImage) {
            h.imageFrame.setVisibility(View.VISIBLE);
            bindAccentPanel(h.image, item.accentColor, item.accentIcon);
        } else if (item.showImage) {
            h.imageFrame.setVisibility(View.VISIBLE);
            UiKit.loadImage(h.image, item.imageUrl);
        } else {
            h.imageFrame.setVisibility(View.GONE);
        }
        h.play.setVisibility(item.video && h.imageFrame.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> onClick.onClick(item));
    }

    /**
     * Website-style placeholder for an item with a color but no picture: a soft diagonal wash of
     * the color with the icon in white on a solid tile of it.
     */
    private static void bindAccentPanel(@NonNull ImageView iv, int color, int icon) {
        android.content.Context c = iv.getContext();
        GradientDrawable wash = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{withAlpha(color, 0x2E), withAlpha(color, 0x12)});
        wash.setCornerRadius(UiKit.dp(c, 12));
        iv.setBackground(wash);

        int tileSize = UiKit.dp(c, 44);
        GradientDrawable tile = new GradientDrawable();
        tile.setColor(color);
        tile.setCornerRadius(UiKit.dp(c, 12));
        tile.setSize(tileSize, tileSize);
        Drawable glyph = icon == 0 ? null : ContextCompat.getDrawable(c, icon);
        if (glyph == null) {
            iv.setImageDrawable(tile);
        } else {
            glyph = glyph.mutate();
            glyph.setTint(Color.WHITE);
            LayerDrawable layers = new LayerDrawable(new Drawable[]{tile, glyph});
            int inset = UiKit.dp(c, 11);
            layers.setLayerInset(1, inset, inset, inset, inset);
            iv.setImageDrawable(layers);
        }
        iv.setScaleType(ImageView.ScaleType.CENTER);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    /** Recycled views reset to no icon when the item has none; a colored item gets a dot. */
    private static void bindMetaIcon(TextView tv, int icon, int accent) {
        android.graphics.drawable.Drawable d = null;
        if (icon == 0 && accent != 0) {
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(accent);
            int size = UiKit.dp(tv.getContext(), 8);
            dot.setBounds(0, 0, size, size);
            d = dot;
        } else if (icon != 0) {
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

    private static void bindOptional(TextView tv, CharSequence text) {
        tv.setText(text);
        tv.setVisibility(text.length() == 0 ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final View imageFrame;
        final ImageView image;
        final ImageView play;
        final TextView badge;
        final TextView title;
        final TextView subtitle;
        final TextView meta;
        final TextView value;

        Holder(@NonNull View v) {
            super(v);
            imageFrame = v.findViewById(R.id.imageFrame);
            image = v.findViewById(R.id.ivImage);
            play = v.findViewById(R.id.ivPlay);
            // Rounded corners for photos, video stills and the color panel alike.
            final float radius = UiKit.dp(v.getContext(), 12);
            imageFrame.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                }
            });
            imageFrame.setClipToOutline(true);
            badge = v.findViewById(R.id.tvBadge);
            title = v.findViewById(R.id.tvTitle);
            subtitle = v.findViewById(R.id.tvSubtitle);
            meta = v.findViewById(R.id.tvMeta);
            value = v.findViewById(R.id.tvValue);
        }
    }
}
