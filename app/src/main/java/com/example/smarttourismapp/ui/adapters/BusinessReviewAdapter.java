package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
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
        Context context = holder.itemView.getContext();
        holder.tvReviewerInitials.setText(item.getInitials());
        holder.tvReviewerName.setText(item.getAuthorName());
        holder.tvReviewTime.setText(context.getString(R.string.fmt_bullet_prefix, item.getTimeAgo()));
        holder.tvReviewRating.setText(item.getRating());
        holder.tvVerifiedOrder.setText(R.string.biz_review_verified_order);
        holder.tvIssueCategory.setText(item.getIssueCategory());
        holder.tvReviewQuote.setText(context.getString(R.string.biz_quote_fmt, item.getQuote()));

        if (item.isComplaint()) {
            holder.tvReviewerInitials.setBackgroundResource(R.drawable.bg_biz_avatar_soft_red);
            holder.tvReviewerInitials.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.app_danger));
            holder.tvReviewRating.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_notif_amber));
            holder.tvBranchBadge.setBackgroundResource(R.drawable.bg_biz_complaint_tag);
            holder.tvBranchBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_complaint_text));
            holder.tvBranchBadge.setText(context.getString(R.string.biz_review_badge_complaint, item.getBranchName()));
        } else {
            holder.tvReviewerInitials.setBackgroundResource(R.drawable.bg_biz_avatar_soft_blue);
            holder.tvReviewerInitials.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.app_dialog_accent));
            holder.tvReviewRating.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_growth_text));
            holder.tvBranchBadge.setBackgroundResource(R.drawable.bg_biz_recommendation_tag);
            holder.tvBranchBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_growth_text));
            holder.tvBranchBadge.setText(context.getString(R.string.biz_review_badge_recommended, item.getBranchName()));
        }

        if (item.hasOwnerReply()) {
            holder.tvReplyBadge.setVisibility(View.VISIBLE);
            holder.tvOwnerReplyPreview.setText(context.getString(R.string.biz_review_your_reply, item.getOwnerReply()));
            holder.tvOwnerReplyPreview.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_growth_text));
        } else {
            holder.tvReplyBadge.setVisibility(View.GONE);
            holder.tvOwnerReplyPreview.setText(R.string.biz_review_tap_to_reply);
            holder.tvOwnerReplyPreview.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.app_dialog_accent));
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
