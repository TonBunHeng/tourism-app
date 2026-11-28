package com.example.smarttourismapp.ui.adapters;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.BusinessConversation;

import java.util.ArrayList;
import java.util.List;

public class BusinessInboxAdapter extends RecyclerView.Adapter<BusinessInboxAdapter.ViewHolder> {

    public interface OnConversationClickListener {
        void onConversationClick(BusinessConversation conversation);
    }

    private final List<BusinessConversation> items = new ArrayList<>();
    private final OnConversationClickListener listener;

    public BusinessInboxAdapter(OnConversationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<BusinessConversation> list) {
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
                .inflate(R.layout.item_business_message, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BusinessConversation item = items.get(position);
        holder.tvAvatarInitials.setText(item.getInitials());
        holder.tvAvatarInitials.setBackgroundResource(
                item.isSoftBlueAvatar()
                        ? R.drawable.bg_biz_avatar_soft_blue
                        : R.drawable.bg_biz_avatar_soft_lavender
        );
        holder.viewOnlineDot.setVisibility(item.isOnline() ? View.VISIBLE : View.GONE);

        holder.tvSenderName.setText(item.getSenderName());
        holder.tvMessagePreview.setText(item.getLastMessage());
        holder.tvMessageTime.setText(item.getTimeLabel());

        boolean hasUnread = item.getUnreadCount() > 0;
        holder.tvMessageTime.setTextColor(ContextCompat.getColor(
                holder.itemView.getContext(),
                hasUnread ? R.color.app_dialog_accent : R.color.traveller_text_muted
        ));
        holder.tvMessagePreview.setTextColor(ContextCompat.getColor(
                holder.itemView.getContext(),
                hasUnread ? R.color.app_text_secondary : R.color.traveller_text_muted
        ));
        holder.tvMessagePreview.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);

        if (hasUnread) {
            holder.tvUnreadCount.setVisibility(View.VISIBLE);
            holder.tvUnreadCount.setText(String.valueOf(item.getUnreadCount()));
        } else {
            holder.tvUnreadCount.setVisibility(View.GONE);
        }

        holder.dividerBottom.setVisibility(position == items.size() - 1 ? View.GONE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onConversationClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvAvatarInitials;
        final View viewOnlineDot;
        final TextView tvSenderName;
        final TextView tvMessagePreview;
        final TextView tvMessageTime;
        final TextView tvUnreadCount;
        final View dividerBottom;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatarInitials = itemView.findViewById(R.id.tvAvatarInitials);
            viewOnlineDot = itemView.findViewById(R.id.viewOnlineDot);
            tvSenderName = itemView.findViewById(R.id.tvSenderName);
            tvMessagePreview = itemView.findViewById(R.id.tvMessagePreview);
            tvMessageTime = itemView.findViewById(R.id.tvMessageTime);
            tvUnreadCount = itemView.findViewById(R.id.tvUnreadCount);
            dividerBottom = itemView.findViewById(R.id.dividerBottom);
        }
    }
}
