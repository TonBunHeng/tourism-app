package com.example.smarttourismapp.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.BusinessReview;

import java.util.ArrayList;
import java.util.List;

public class BusinessReviewAdapter extends RecyclerView.Adapter<BusinessReviewAdapter.ViewHolder> {

    public interface OnReviewClickListener {
        void onReviewClicked(BusinessReview review);
    }

    private final List<BusinessReview> items = new ArrayList<>();
    @Nullable
    private final OnReviewClickListener listener;

    public BusinessReviewAdapter() {
        this(null);
    }

    public BusinessReviewAdapter(@Nullable OnReviewClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<BusinessReview> list) {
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
                .inflate(R.layout.item_business_review, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BusinessReview item = items.get(position);
        holder.tvReviewerInitials.setText(item.getInitials());
        holder.tvReviewerName.setText(item.getAuthorName());
        holder.tvReviewTime.setText("• " + item.getTimeAgo());
        holder.tvReviewRating.setText(item.getRating());
        holder.tvVerifiedOrder.setText("• Verified Order");
        holder.tvIssueCategory.setText(item.getIssueCategory());
        holder.tvReviewQuote.setText("\"" + item.getQuote() + "\"");

        if (item.isComplaint()) {
            holder.tvReviewerInitials.setBackgroundResource(R.drawable.bg_biz_avatar_soft_red);
            holder.tvReviewerInitials.setTextColor(0xFFEF4444);
            holder.tvReviewRating.setTextColor(0xFFD97706);
            holder.tvBranchBadge.setBackgroundResource(R.drawable.bg_biz_complaint_tag);
            holder.tvBranchBadge.setTextColor(0xFFB45309);
            holder.tvBranchBadge.setText("Complaint • " + item.getBranchName());
        } else {
            holder.tvReviewerInitials.setBackgroundResource(R.drawable.bg_biz_avatar_soft_blue);
            holder.tvReviewerInitials.setTextColor(0xFF003E83);
            holder.tvReviewRating.setTextColor(0xFF15803D);
            holder.tvBranchBadge.setBackgroundResource(R.drawable.bg_biz_recommendation_tag);
            holder.tvBranchBadge.setTextColor(0xFF15803D);
            holder.tvBranchBadge.setText("Recommended • " + item.getBranchName());
        }

        if (item.hasOwnerReply()) {
            holder.tvReplyBadge.setVisibility(View.VISIBLE);
            holder.tvOwnerReplyPreview.setText("Your reply: \"" + item.getOwnerReply() + "\"");
            holder.tvOwnerReplyPreview.setTextColor(0xFF15803D);
        } else {
            holder.tvReplyBadge.setVisibility(View.GONE);
            holder.tvOwnerReplyPreview.setText("Tap to view details & reply →");
            holder.tvOwnerReplyPreview.setTextColor(0xFF003E83);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReviewClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvReviewerInitials;
        final TextView tvReviewerName;
        final TextView tvReviewTime;
        final TextView tvReviewRating;
        final TextView tvVerifiedOrder;
        final TextView tvBranchBadge;
        final TextView tvReplyBadge;
        final TextView tvIssueCategory;
        final TextView tvReviewQuote;
        final TextView tvOwnerReplyPreview;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvReviewerInitials = itemView.findViewById(R.id.tvReviewerInitials);
            tvReviewerName = itemView.findViewById(R.id.tvReviewerName);
            tvReviewTime = itemView.findViewById(R.id.tvReviewTime);
            tvReviewRating = itemView.findViewById(R.id.tvReviewRating);
            tvVerifiedOrder = itemView.findViewById(R.id.tvVerifiedOrder);
            tvBranchBadge = itemView.findViewById(R.id.tvBranchBadge);
            tvReplyBadge = itemView.findViewById(R.id.tvReplyBadge);
            tvIssueCategory = itemView.findViewById(R.id.tvIssueCategory);
            tvReviewQuote = itemView.findViewById(R.id.tvReviewQuote);
            tvOwnerReplyPreview = itemView.findViewById(R.id.tvOwnerReplyPreview);
        }
    }
}
