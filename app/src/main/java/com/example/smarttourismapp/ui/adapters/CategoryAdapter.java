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
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.CategoryChip;

import java.util.List;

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

        holder.tvChipLabel.setText(getLocalizedCategoryLabel(context, chip.getKey(), chip.getLabel()));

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

    public static String getLocalizedCategoryLabel(@NonNull Context context, String key, String defaultLabel) {
        if (key == null) {
            return defaultLabel != null ? defaultLabel : "";
        }
        switch (key) {
            case "All":
                return context.getString(R.string.category_all);
            case "Historical":
                return context.getString(R.string.category_historical);
            case "Nature":
                return context.getString(R.string.category_nature);
            case "Culture":
                return context.getString(R.string.category_culture);
            case "Beaches":
                return context.getString(R.string.category_beaches);
            case "Activities":
                return context.getString(R.string.category_activities);
            default:
                return defaultLabel != null ? defaultLabel : key;
        }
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
