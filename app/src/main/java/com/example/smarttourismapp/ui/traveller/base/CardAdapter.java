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
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;

import java.util.ArrayList;
import java.util.List;

public class CardAdapter extends RecyclerView.Adapter<CardAdapter.Holder> {

    public interface OnItemClick {
        void onClick(@NonNull CardItem item);
    }

    private final List<CardItem> items = new ArrayList<>();
    private final OnItemClick onClick;
    private final boolean large;

    public CardAdapter(@NonNull OnItemClick onClick) {
        this(onClick, false);
    }

    /** @param large full-width cards with the picture on top instead of compact rows */
    public CardAdapter(@NonNull OnItemClick onClick, boolean large) {
        this.onClick = onClick;
        this.large = large;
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

    /** Shows or hides shimmering placeholder cards after the last item while the next page loads. */
    public void setLoadingMore(boolean show) {
        if (show == loadingMore) {
            return;
        }
        loadingMore = show;
        if (show) {
            notifyItemInserted(items.size());
        } else {
            notifyItemRemoved(items.size());
        }
    }

    /** Real items only, without the loading footer. */
    public int getDataCount() {
        return items.size();
    }

    private static final int TYPE_ROW = 0;
    private static final int TYPE_LARGE = 1;
    private static final int TYPE_SHOWCASE = 2;
    private static final int TYPE_LOADING = 3;

    private boolean loadingMore;

    @Override
    public int getItemViewType(int position) {
        if (position >= items.size()) {
            return TYPE_LOADING;
        }
        if (items.get(position).showcase) {
            return TYPE_SHOWCASE;
        }
        return large ? TYPE_LARGE : TYPE_ROW;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_LOADING) {
            // Two placeholder cards in the same look as the list; the holder finds no card views.
            return new Holder(SkeletonHelper.cardSkeleton(parent.getContext(), large, 2), false);
        }
        int layout = viewType == TYPE_SHOWCASE ? R.layout.item_parity_card_showcase
                : viewType == TYPE_LARGE ? R.layout.item_parity_card_large : R.layout.item_parity_card;
        View v = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new Holder(v, viewType != TYPE_SHOWCASE);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        if (position >= items.size()) {
            return; // loading footer: nothing to bind
        }
        CardItem item = items.get(position);
        if (item.showcase) {
            bindShowcase(h, item);
            return;
        }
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
     * The website's province and category cards: name over the picture, count pill, description,
     * footer CTA. An item with its own color (a category) also gets a color strip on top, dots in
     * the pill and footer, and that color's panel when it has no picture.
     */
    private void bindShowcase(@NonNull Holder h, @NonNull CardItem item) {
        android.content.Context c = h.itemView.getContext();
        int accent = item.accentColor;
        h.title.setText(item.title);
        bindOptional(h.subtitle, item.subtitle);
        bindOptional(h.meta, item.meta);
        bindOptional(h.badge, item.badge);
        bindOptional(h.value, item.value);
        h.badge.setTextColor(ContextCompat.getColor(c,
                accent != 0 ? R.color.traveller_text_dark : R.color.app_dialog_accent));
        bindDot(h.badge, accent, 8);
        if (h.footer != null) {
            h.footer.setText(item.footer);
            bindDot(h.footer, accent, 10);
        }
        if (h.accentStrip != null) {
            h.accentStrip.setVisibility(accent != 0 ? View.VISIBLE : View.GONE);
            h.accentStrip.setBackgroundColor(accent);
        }

        boolean hasImage = item.imageUrl != null && !item.imageUrl.isEmpty();
        h.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (hasImage) {
            h.image.setBackgroundResource(R.drawable.bg_shimmer_image_placeholder);
            UiKit.loadImage(h.image, item.imageUrl);
        } else {
            com.bumptech.glide.Glide.with(h.image).clear(h.image);
            h.image.setImageDrawable(null);
            if (accent != 0) {
                bindAccentPanel(h.image, accent, item.fallbackIcon, 0, 56);
            } else {
                h.image.setBackgroundResource(R.drawable.bg_showcase_fallback);
            }
        }
        if (h.fallbackIcon != null) {
            if (!hasImage && accent == 0 && item.fallbackIcon != 0) {
                h.fallbackIcon.setImageResource(item.fallbackIcon);
                h.fallbackIcon.setVisibility(View.VISIBLE);
            } else {
                h.fallbackIcon.setVisibility(View.GONE);
            }
        }
        h.play.setVisibility(item.video ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> onClick.onClick(item));
    }

    /**
     * Website-style placeholder for an item with a color but no picture: a soft diagonal wash of
     * the color with the icon in white on a solid tile of it.
     */
    private static void bindAccentPanel(@NonNull ImageView iv, int color, int icon) {
        bindAccentPanel(iv, color, icon, 12, 44);
    }

    private static void bindAccentPanel(@NonNull ImageView iv, int color, int icon,
                                        int cornerDp, int tileDp) {
        android.content.Context c = iv.getContext();
        GradientDrawable wash = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{withAlpha(color, 0x2E), withAlpha(color, 0x12)});
        wash.setCornerRadius(UiKit.dp(c, cornerDp));
        iv.setBackground(wash);

        int tileSize = UiKit.dp(c, tileDp);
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
            int inset = tileSize / 4;
            layers.setLayerInset(1, inset, inset, inset, inset);
            iv.setImageDrawable(layers);
        }
        iv.setScaleType(ImageView.ScaleType.CENTER);
    }

    /** A small dot of the item's color before the text, or nothing when it has no color. */
    private static void bindDot(@NonNull TextView tv, int color, int sizeDp) {
        GradientDrawable dot = null;
        if (color != 0) {
            dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(color);
            int size = UiKit.dp(tv.getContext(), sizeDp);
            dot.setBounds(0, 0, size, size);
        }
        tv.setCompoundDrawablesRelative(dot, null, null, null);
        tv.setCompoundDrawablePadding(dot == null ? 0 : UiKit.dp(tv.getContext(), 6));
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
        return items.size() + (loadingMore ? 1 : 0);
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
        /** Showcase cards only; null in the other layouts. */
        final TextView footer;
        final ImageView fallbackIcon;
        final View accentStrip;

        Holder(@NonNull View v, boolean roundImage) {
            super(v);
            imageFrame = v.findViewById(R.id.imageFrame);
            image = v.findViewById(R.id.ivImage);
            play = v.findViewById(R.id.ivPlay);
            footer = v.findViewById(R.id.tvFooter);
            fallbackIcon = v.findViewById(R.id.ivFallbackIcon);
            accentStrip = v.findViewById(R.id.vAccentStrip);
            if (roundImage) {
                // Rounded corners for photos, video stills and the color panel alike.
                final float radius = UiKit.dp(v.getContext(), 12);
                imageFrame.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, android.graphics.Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                    }
                });
                imageFrame.setClipToOutline(true);
            }
            badge = v.findViewById(R.id.tvBadge);
            title = v.findViewById(R.id.tvTitle);
            subtitle = v.findViewById(R.id.tvSubtitle);
            meta = v.findViewById(R.id.tvMeta);
            value = v.findViewById(R.id.tvValue);
        }
    }
}
