package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.CategoryChip;

import java.util.List;
import java.util.Locale;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    public interface OnCategorySelectedListener {
        void onCategorySelected(CategoryChip category);
    }

    private final List<CategoryChip> categories;
    private final OnCategorySelectedListener listener;
    private String selectedKey;

    public CategoryAdapter(List<CategoryChip> categories, String initialSelectedKey, OnCategorySelectedListener listener) {
        this.categories = categories;
        this.selectedKey = initialSelectedKey;
        this.listener = listener;
    }

    public void setSelectedKey(String selectedKey) {
        this.selectedKey = selectedKey;
        notifyDataSetChanged();
    }

    public void updateCategories(List<CategoryChip> newCategories, String selectedKey) {
        this.categories.clear();
        this.categories.addAll(newCategories);
        this.selectedKey = selectedKey;
        notifyDataSetChanged();
    }

    /**
     * Returns the adapter position of the chip carrying the given key, or -1 when absent.
     * Used to scroll the chip strip to the selected category.
     */
    public int indexOfKey(@Nullable String key) {
        if (key == null) {
            return -1;
        }
        for (int i = 0; i < categories.size(); i++) {
            if (key.equals(categories.get(i).getKey())) {
                return i;
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_chip, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CategoryChip chip = categories.get(position);
        Context context = holder.itemView.getContext();
        boolean isSelected = chip.getKey().equals(selectedKey);

        holder.tvChipLabel.setText(displayLabel(context, position));

        if (isSelected) {
            holder.chipContainer.setBackgroundResource(R.drawable.bg_chip_selected);
            holder.tvChipLabel.setTextColor(Color.WHITE);
        } else {
            holder.chipContainer.setBackgroundResource(R.drawable.bg_chip_unselected);
            holder.tvChipLabel.setTextColor(ContextCompat.getColor(context, R.color.traveller_text_dark));
        }

        if (chip.isShowDot() && !isSelected) {
            holder.viewDot.setVisibility(View.VISIBLE);
            holder.viewDot.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, chip.getDotColorRes()))
            );
        } else if (chip.isShowDot()) {
            holder.viewDot.setVisibility(View.VISIBLE);
            holder.viewDot.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, chip.getDotColorRes()))
            );
        } else {
            holder.viewDot.setVisibility(View.GONE);
        }

        holder.chipContainer.setOnClickListener(v -> {
            if (!chip.getKey().equals(selectedKey)) {
                setSelectedKey(chip.getKey());
            }
            if (listener != null) {
                listener.onCategorySelected(chip);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    /**
     * Localized label for the chip at {@code position}. Different server categories can share a
     * localized label (for example two kinds of park); a later chip then keeps its server name
     * so the row never shows two identical chips.
     */
    private String displayLabel(@NonNull Context context, int position) {
        CategoryChip chip = categories.get(position);
        String label = getLocalizedCategoryLabel(context, chip.getKey(), chip.getLabel());
        for (int i = 0; i < position; i++) {
            CategoryChip earlier = categories.get(i);
            if (label.equalsIgnoreCase(getLocalizedCategoryLabel(context, earlier.getKey(), earlier.getLabel()))) {
                return chip.getLabel() != null && !chip.getLabel().trim().isEmpty() ? chip.getLabel() : label;
            }
        }
        return label;
    }

    public static String getLocalizedCategoryLabel(@NonNull Context context, String key, String defaultLabel) {
        int labelRes = resolveCategoryLabelRes(key != null ? key : defaultLabel);
        if (labelRes != 0) {
            return context.getString(labelRes);
        }
        if (defaultLabel != null && !defaultLabel.trim().isEmpty()) {
            return defaultLabel;
        }
        return key != null ? key : "";
    }

    /**
     * True when the raw category name maps to the localized "Food" chip, so callers can
     * resolve the exact server key (for example "Culinary") instead of a hard-coded name.
     */
    public static boolean isFoodCategory(@Nullable String rawCategory) {
        return resolveCategoryLabelRes(rawCategory) == R.string.category_food;
    }

    /**
     * Maps a category key coming from the API (or the seeded defaults) to its localized label.
     * Returns 0 when the category is unknown so the server-provided name is kept as-is.
     */
    @StringRes
    static int resolveCategoryLabelRes(@Nullable String rawCategory) {
        if (rawCategory == null) {
            return 0;
        }
        String key = rawCategory.trim().toLowerCase(Locale.US);
        if (key.isEmpty()) {
            return 0;
        }
        if (key.equals("all") || key.equals("all cambodia") || key.equals("all destinations")) {
            return R.string.category_all;
        }
        if (key.contains("temple") || key.contains("pagoda")) {
            return R.string.category_temples;
        }
        // Before "historical": the server's "Cultural & Heritage" is a culture category.
        if (key.contains("cultur")) {
            return R.string.category_culture;
        }
        if (key.contains("museum")) {
            return R.string.category_museum;
        }
        if (key.contains("historical") || key.contains("historic") || key.contains("heritage")) {
            return R.string.category_historical;
        }
        if (key.contains("beach") || key.contains("coast")) {
            return R.string.category_beaches;
        }
        if (key.contains("island")) {
            return R.string.category_islands;
        }
        // Before "nature": "Eco-Tourism & Wildlife" is its own category on the server.
        if (key.startsWith("eco") || key.contains(" eco")) {
            return R.string.category_ecotourism;
        }
        if (key.contains("nature") || key.contains("waterfall")
                || key.contains("mountain") || key.contains("park")) {
            return R.string.category_nature;
        }
        if (key.contains("palace")) {
            return R.string.category_palace;
        }
        if (key.contains("food") || key.contains("cuisine") || key.contains("dining")
                || key.contains("restaurant")) {
            return R.string.category_food;
        }
        if (key.contains("wildlife") || key.contains("animal") || key.contains("bird")) {
            return R.string.category_wildlife;
        }
        if (key.contains("shopping") || key.contains("market")) {
            return R.string.category_shopping;
        }
        if (key.contains("entertainment") || key.contains("nightlife") || key.contains("show")) {
            return R.string.category_entertainment;
        }
        if (key.contains("adventure") || key.contains("trek") || key.contains("hike")) {
            return R.string.category_adventure;
        }
        if (key.contains("activity") || key.contains("activities") || key.contains("tour")) {
            return R.string.category_activities;
        }
        return 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout chipContainer;
        final View viewDot;
        final TextView tvChipLabel;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            chipContainer = itemView.findViewById(R.id.chipContainer);
            viewDot = itemView.findViewById(R.id.viewDot);
            tvChipLabel = itemView.findViewById(R.id.tvChipLabel);
        }
    }
}
