package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.model.Destination;
import com.google.android.material.chip.ChipGroup;

import java.util.List;
import java.util.Locale;

public class DestinationAdapter extends RecyclerView.Adapter<DestinationAdapter.ViewHolder> {

    public static final int VIEW_TYPE_LIST = 0;
    public static final int VIEW_TYPE_GRID = 1;

    public interface OnDestinationActionListener {
        void onDestinationClicked(Destination destination);
        void onBookmarkToggled(Destination destination, int position);
    }

    private final List<Destination> destinations;
    private final OnDestinationActionListener listener;
    private boolean isGridMode = false;
    /** Cards per row in grid mode. Home and Explore show one wide picture card per row. */
    private int gridColumns = DEFAULT_GRID_COLUMNS;

    public static final int DEFAULT_GRID_COLUMNS = 1;

    /** Food places: show the price range label and the opening hours on the picture card. */
    private boolean showPriceRangeAndHours = false;

    public DestinationAdapter(List<Destination> destinations, OnDestinationActionListener listener) {
        this.destinations = destinations;
        this.listener = listener;
    }

    public void setGridMode(boolean gridMode) {
        if (this.isGridMode != gridMode) {
            this.isGridMode = gridMode;
            notifyDataSetChanged();
        }
    }

    public void setShowPriceRangeAndHours(boolean show) {
        if (showPriceRangeAndHours != show) {
            showPriceRangeAndHours = show;
            notifyDataSetChanged();
        }
    }

    public boolean isGridMode() {
        return isGridMode;
    }

    public void setGridColumns(int columns) {
        int next = Math.max(1, columns);
        if (gridColumns != next) {
            gridColumns = next;
            notifyDataSetChanged();
        }
    }

    @Override
    public int getItemViewType(int position) {
        return isGridMode ? VIEW_TYPE_GRID : VIEW_TYPE_LIST;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutRes = (viewType == VIEW_TYPE_GRID)
                ? R.layout.item_destination_grid
                : R.layout.item_destination_list;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        ViewHolder holder = new ViewHolder(view);
        if (viewType == VIEW_TYPE_GRID) {
            // Rounded photo corners, like the Events cards.
            View imageFrame = view.findViewById(R.id.imageFrame);
            final float radius = dpToPx(parent.getContext(), 12);
            imageFrame.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View v, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
                }
            });
            imageFrame.setClipToOutline(true);
        }
        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Destination item = destinations.get(position);
        Context context = holder.itemView.getContext();

        String resolvedUrl = ApiClient.resolveMediaUrl(item.getImageUrl());
        if (resolvedUrl != null) {
            Glide.with(context)
                    .load(resolvedUrl)
                    .placeholder(R.drawable.bg_shimmer_image_placeholder)
                    .error(item.getImageResId())
                    .transition(DrawableTransitionOptions.withCrossFade(250))
                    .centerCrop()
                    .into(holder.ivDestination);
        } else {
            holder.ivDestination.setImageResource(item.getImageResId());
        }
        if (holder.ivTransportIcon != null && item.getOverlayIconResId() != 0) {
            holder.ivTransportIcon.setImageResource(item.getOverlayIconResId());
        }
        holder.tvProvince.setText(item.getProvince());
        holder.tvTitle.setText(item.getTitle());
        if (holder.tvCategory != null) {
            // Events-style card: category pill and a plain "★ rating (reviews)" meta line.
            String category = item.getRawCategoryName() != null && !item.getRawCategoryName().isEmpty()
                    ? item.getRawCategoryName() : item.getCategory();
            holder.tvCategory.setText(category);
            com.example.smarttourismapp.ui.traveller.base.UiKit.stylePill(
                    holder.tvCategory, com.example.smarttourismapp.ui.traveller.base.UiKit.Tone.INFO);
            holder.tvCategory.setVisibility(category == null || category.isEmpty() ? View.GONE : View.VISIBLE);
            holder.tvRating.setText(item.getRating() > 0
                    ? String.format(Locale.US, "★ %.1f (%s)", item.getRating(), item.getReviewCount())
                    : "");
        } else {
            holder.tvRating.setText(String.format(Locale.US, "%.1f (%s)", item.getRating(), item.getReviewCount()));
        }
        String priceRange = item.getPriceLabel();
        if (showPriceRangeAndHours && priceRange != null && !priceRange.trim().isEmpty()) {
            holder.tvPrice.setText(priceRange.trim());
        } else {
            holder.tvPrice.setText(item.getPricePerDay() > 0
                    ? String.format(Locale.US, "$%d", item.getPricePerDay())
                    : context.getString(R.string.ix_free));
        }
        if (holder.layoutHours != null) {
            String hours = item.getBestTime();
            boolean showHours = showPriceRangeAndHours && hours != null && !hours.trim().isEmpty();
            holder.tvHours.setText(showHours ? hours.trim() : "");
            holder.layoutHours.setVisibility(showHours ? View.VISIBLE : View.GONE);
        }
        // The compact grid card has no transport pill, tags or details button.
        if (holder.tvTransport != null) {
            String transport = isGridMode ? item.getTransportGridLabel() : item.getTransportListLabel();
            holder.tvTransport.setText(transport);
            // Hide the pill when the backend sent no duration instead of showing an empty badge.
            View badge = (View) holder.tvTransport.getParent();
            badge.setVisibility(transport == null || transport.trim().isEmpty() ? View.GONE : View.VISIBLE);
        }

        holder.btnBookmark.setImageResource(
                item.isBookmarked() ? R.drawable.ic_saved_heart_filled : R.drawable.ic_saved_heart_outline
        );

        if (holder.chipGroupTags != null) {
            bindTags(context, holder.chipGroupTags, item);
        }

        holder.btnBookmark.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
                return;
            }
            item.setBookmarked(!item.isBookmarked());
            notifyItemChanged(pos);
            if (listener != null) {
                listener.onBookmarkToggled(item, pos);
            }
        });

        View.OnClickListener openClick = v -> {
            if (listener != null) {
                listener.onDestinationClicked(item);
            }
        };
        holder.itemView.setOnClickListener(openClick);
        if (holder.btnExplore != null) {
            holder.btnExplore.setOnClickListener(openClick);
        }
    }

    /**
     * Two columns in grid mode, one in list mode. The grid card has a 6dp side margin, so the
     * list padding shrinks by the same amount to keep the cards on the screen's 20dp edge.
     */
    public static void applyLayout(@NonNull RecyclerView recyclerView, boolean gridMode) {
        applyLayout(recyclerView, gridMode, DEFAULT_GRID_COLUMNS);
    }

    /** @param gridColumns cards per row in grid mode */
    public static void applyLayout(@NonNull RecyclerView recyclerView, boolean gridMode, int gridColumns) {
        Context context = recyclerView.getContext();
        RecyclerView.LayoutManager current = recyclerView.getLayoutManager();
        boolean isGrid = current instanceof GridLayoutManager;
        if (current == null || isGrid != gridMode) {
            recyclerView.setLayoutManager(gridMode
                    ? new GridLayoutManager(context, gridColumns)
                    : new LinearLayoutManager(context));
        } else if (isGrid && ((GridLayoutManager) current).getSpanCount() != gridColumns) {
            ((GridLayoutManager) current).setSpanCount(gridColumns);
        }
        int padH = Math.round((gridMode ? 14 : 20) * context.getResources().getDisplayMetrics().density);
        recyclerView.setPadding(padH, recyclerView.getPaddingTop(), padH, recyclerView.getPaddingBottom());
    }

    private void bindTags(Context context, ChipGroup chipGroup, Destination item) {
        chipGroup.removeAllViews();
        int padH = dpToPx(context, isGridMode ? 11 : 9);
        int padV = dpToPx(context, isGridMode ? 5 : 4);
        float textSizeSp = isGridMode ? 11.5f : 10.5f;

        if (item.getTags() != null) {
            for (String tag : item.getTags()) {
                chipGroup.addView(createTagView(context, tag, false, false, padH, padV, textSizeSp));
            }
        }
        if (item.getHighlightTag() != null && !item.getHighlightTag().isEmpty()) {
            boolean isGreenHighlight = "Nature".equalsIgnoreCase(item.getCategory())
                    || "Hiking".equalsIgnoreCase(item.getHighlightTag());
            chipGroup.addView(createTagView(
                    context,
                    item.getHighlightTag(),
                    true,
                    isGreenHighlight,
                    padH,
                    padV,
                    textSizeSp
            ));
        }
    }

    private TextView createTagView(
            Context context,
            String text,
            boolean highlighted,
            boolean greenHighlight,
            int padH,
            int padV,
            float textSizeSp
    ) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
        tv.setIncludeFontPadding(false);
        tv.setPadding(padH, padV, padH, padV);
        tv.setTypeface(Typeface.DEFAULT, highlighted ? Typeface.BOLD : Typeface.NORMAL);
        if (highlighted && greenHighlight) {
            tv.setBackgroundResource(R.drawable.bg_tag_highlight_green);
            tv.setTextColor(ContextCompat.getColor(context, R.color.traveller_tag_green_text));
        } else if (highlighted) {
            tv.setBackgroundResource(R.drawable.bg_tag_highlight);
            tv.setTextColor(ContextCompat.getColor(context, R.color.traveller_tag_highlight_text));
        } else {
            tv.setBackgroundResource(R.drawable.bg_tag_default);
            tv.setTextColor(ContextCompat.getColor(context, R.color.traveller_tag_text));
        }
        return tv;
    }

    private int dpToPx(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    @Override
    public int getItemCount() {
        return destinations.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivDestination;
        final ImageView ivTransportIcon;
        final ImageButton btnBookmark;
        final TextView tvTransport;
        final TextView tvProvince;
        final TextView tvRating;
        final TextView tvTitle;
        /** Category pill; only on the Events-style picture card. */
        final TextView tvCategory;
        final ChipGroup chipGroupTags;
        final TextView tvPrice;
        final LinearLayout btnExplore;
        /** Opening-hours row; only on the picture card. */
        final View layoutHours;
        final TextView tvHours;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivDestination = itemView.findViewById(R.id.ivDestination);
            ivTransportIcon = itemView.findViewById(R.id.ivTransportIcon);
            btnBookmark = itemView.findViewById(R.id.btnBookmark);
            tvTransport = itemView.findViewById(R.id.tvTransport);
            tvProvince = itemView.findViewById(R.id.tvProvince);
            tvRating = itemView.findViewById(R.id.tvRating);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            chipGroupTags = itemView.findViewById(R.id.chipGroupTags);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            btnExplore = itemView.findViewById(R.id.btnExplore);
            layoutHours = itemView.findViewById(R.id.layoutHours);
            tvHours = itemView.findViewById(R.id.tvHours);
        }
    }
}
