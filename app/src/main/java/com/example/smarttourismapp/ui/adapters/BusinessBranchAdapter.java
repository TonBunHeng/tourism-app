package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.response.BusinessBranchDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessBranchAdapter extends RecyclerView.Adapter<BusinessBranchAdapter.ViewHolder> {

    public interface OnBranchActionListener {
        void onBranchClicked(BusinessBranchDto branch);
        void onUploadPhotoClicked(BusinessBranchDto branch);
    }

    private final List<BusinessBranchDto> items = new ArrayList<>();
    private final OnBranchActionListener listener;

    public BusinessBranchAdapter(OnBranchActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<BusinessBranchDto> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_business_branch, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BusinessBranchDto item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvBranchName.setText(item.getName() != null ? item.getName() : "Branch Location");

        StringBuilder meta = new StringBuilder();
        if (item.getManagerName() != null && !item.getManagerName().isEmpty()) {
            meta.append(item.isWarehouse() ? "Lead: " : "Manager: ").append(item.getManagerName());
        } else if (item.getAddress() != null && !item.getAddress().isEmpty()) {
            meta.append(item.getAddress());
        } else {
            meta.append("Siem Reap, Cambodia");
        }
        if (item.getStaffCount() > 0) {
            meta.append(" • ").append(item.getStaffCount()).append(item.isWarehouse() ? " staff assigned" : " staff on duty");
        } else if (item.getPhone() != null && !item.getPhone().isEmpty()) {
            meta.append(" • ").append(item.getPhone());
        }
        holder.tvBranchMeta.setText(meta.toString());

        String status = item.getStatus() != null && !item.getStatus().isEmpty()
                ? item.getStatus()
                : (item.isWarehouse() ? "Dispatch" : "Open");
        holder.tvBranchStatus.setText(status);
        boolean isDispatch = item.isWarehouse() || "dispatch".equalsIgnoreCase(status);
        holder.tvBranchStatus.setBackgroundResource(
                isDispatch ? R.drawable.bg_profile_pill_tag : R.drawable.bg_biz_badge_success
        );
        holder.tvBranchStatus.setTextColor(ContextCompat.getColor(
                context,
                isDispatch ? R.color.app_dialog_accent : R.color.biz_growth_text
        ));

        StringBuilder summary = new StringBuilder();
        if (item.isWarehouse() && item.getPendingQueueCount() > 0) {
            summary.append("Fulfillment Queue: ").append(item.getPendingQueueCount()).append(" orders");
            if (item.getOperatingHours() != null && !item.getOperatingHours().isEmpty()) {
                summary.append(" • ").append(item.getOperatingHours());
            }
        } else {
            if (item.getOperatingHours() != null && !item.getOperatingHours().isEmpty()) {
                summary.append("Hours: ").append(item.getOperatingHours());
            }
            if (item.getDescription() != null && !item.getDescription().isEmpty()) {
                if (summary.length() > 0) {
                    summary.append(" • ");
                }
                summary.append(item.getDescription());
            }
        }
        if (summary.length() == 0) {
            summary.append("Active business branch listing");
        }
        holder.tvBranchSummary.setText(summary.toString());

        if (item.getRating() > 0) {
            holder.tvBranchRating.setText(String.format(
                    Locale.US,
                    "★ %.1f (%d reviews)",
                    item.getRating(),
                    item.getReviewCount()
            ));
        } else if (item.getAddress() != null && !item.getAddress().isEmpty()) {
            holder.tvBranchRating.setText(item.getAddress());
        } else {
            holder.tvBranchRating.setText("Active listing");
        }

        String coverUrl = ApiClient.resolveMediaUrl(item.getCoverImageUrl());
        if (coverUrl != null) {
            holder.ivBranchThumb.setPadding(0, 0, 0, 0);
            holder.ivBranchThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(context)
                    .load(coverUrl)
                    .placeholder(item.isWarehouse() ? R.drawable.ic_biz_layers : R.drawable.ic_biz_store)
                    .error(item.isWarehouse() ? R.drawable.ic_biz_layers : R.drawable.ic_biz_store)
                    .centerCrop()
                    .into(holder.ivBranchThumb);
        } else {
            int pad = Math.round(11 * context.getResources().getDisplayMetrics().density);
            holder.ivBranchThumb.setPadding(pad, pad, pad, pad);
            holder.ivBranchThumb.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            holder.ivBranchThumb.setImageResource(item.isWarehouse() ? R.drawable.ic_biz_layers : R.drawable.ic_biz_store);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBranchClicked(item);
            }
        });
        holder.btnUploadBranchPhoto.setOnClickListener(v -> {
            if (listener != null) {
                listener.onUploadPhotoClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivBranchThumb;
        final TextView tvBranchName;
        final TextView tvBranchMeta;
        final TextView tvBranchStatus;
        final TextView tvBranchSummary;
        final TextView tvBranchRating;
        final TextView btnUploadBranchPhoto;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivBranchThumb = itemView.findViewById(R.id.ivBranchThumb);
            tvBranchName = itemView.findViewById(R.id.tvBranchName);
            tvBranchMeta = itemView.findViewById(R.id.tvBranchMeta);
            tvBranchStatus = itemView.findViewById(R.id.tvBranchStatus);
            tvBranchSummary = itemView.findViewById(R.id.tvBranchSummary);
            tvBranchRating = itemView.findViewById(R.id.tvBranchRating);
            btnUploadBranchPhoto = itemView.findViewById(R.id.btnUploadBranchPhoto);
        }
    }
}
