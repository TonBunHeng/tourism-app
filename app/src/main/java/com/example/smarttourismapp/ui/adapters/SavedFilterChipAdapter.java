package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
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

public class SavedFilterChipAdapter extends RecyclerView.Adapter<SavedFilterChipAdapter.ViewHolder> {

    public interface OnChipSelectedListener {
        void onChipSelected(CategoryChip chip);
    }

    private final List<CategoryChip> chips;
    private final OnChipSelectedListener listener;
    private String selectedKey;

    public SavedFilterChipAdapter(
            List<CategoryChip> chips,
            String initialSelectedKey,
            OnChipSelectedListener listener
    ) {
        this.chips = chips;
        this.selectedKey = initialSelectedKey;
        this.listener = listener;
    }

    public void updateChips(List<CategoryChip> updatedChips, String activeKey) {
        chips.clear();
        chips.addAll(updatedChips);
        selectedKey = activeKey;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saved_filter_chip, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CategoryChip chip = chips.get(position);
        Context context = holder.itemView.getContext();
        boolean isSelected = chip.getKey().equals(selectedKey);

        holder.tvChipLabel.setText(chip.getLabel());
        if (isSelected) {
            holder.chipContainer.setBackgroundResource(R.drawable.bg_saved_chip_selected);
            holder.tvChipLabel.setTextColor(Color.WHITE);
            holder.tvChipLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        } else {
            holder.chipContainer.setBackgroundResource(R.drawable.bg_saved_chip_unselected);
            holder.tvChipLabel.setTextColor(ContextCompat.getColor(context, R.color.traveller_text_dark));
            holder.tvChipLabel.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        }

        if (chip.isShowDot()) {
            holder.viewDot.setVisibility(View.VISIBLE);
            holder.viewDot.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, chip.getDotColorRes()))
            );
        } else {
            holder.viewDot.setVisibility(View.GONE);
        }

        holder.chipContainer.setOnClickListener(v -> {
            if (!chip.getKey().equals(selectedKey)) {
                selectedKey = chip.getKey();
                notifyDataSetChanged();
            }
            if (listener != null) {
                listener.onChipSelected(chip);
            }
        });
    }

    @Override
    public int getItemCount() {
        return chips.size();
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
