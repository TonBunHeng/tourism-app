package com.example.smarttourismapp.ui.adapters;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.BusinessNotification;

import java.util.ArrayList;
import java.util.List;

public class BusinessNotificationAdapter extends RecyclerView.Adapter<BusinessNotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClicked(BusinessNotification notification);
    }

    private final List<BusinessNotification> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public BusinessNotificationAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<BusinessNotification> list) {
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
                .inflate(R.layout.item_business_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BusinessNotification item = items.get(position);
        holder.tvNotifCategory.setText(item.getCategoryLabel());
        holder.tvNotifTime.setText(holder.itemView.getContext()
                .getString(R.string.fmt_bullet_prefix, item.getTimeAgo()));
        holder.tvNotifTitle.setText(item.getTitle());
        holder.tvNotifMessage.setText(item.getMessage());
        holder.tvNotifBranch.setText(item.getBranch());

        holder.viewLeftAccent.setVisibility(View.GONE);
        if (item.isUnread()) {
            holder.rootNotifCard.setBackgroundResource(R.drawable.bg_notif_card_unread);
            holder.viewUnreadDot.setVisibility(View.VISIBLE);
            holder.tvNotifTitle.setAlpha(1.0f);
        } else {
            holder.rootNotifCard.setBackgroundResource(R.drawable.bg_notif_card);
            holder.viewUnreadDot.setVisibility(View.GONE);
            holder.tvNotifTitle.setAlpha(0.88f);
        }

        if (item.getType() == BusinessNotification.TYPE_REVIEW) {
            holder.flNotifIconBg.setBackgroundResource(R.drawable.bg_notif_icon_circle_perk);
            holder.ivNotifTypeIcon.setImageResource(R.drawable.ic_star);
            int amber = ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_notif_amber);
            holder.ivNotifTypeIcon.setImageTintList(ColorStateList.valueOf(amber));
            holder.tvNotifCategory.setTextColor(amber);
        } else if (item.getType() == BusinessNotification.TYPE_SYSTEM) {
            holder.flNotifIconBg.setBackgroundResource(R.drawable.bg_notif_icon_circle_guide);
            holder.ivNotifTypeIcon.setImageResource(R.drawable.ic_biz_toggles);
            int indigo = ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_notif_indigo);
            holder.ivNotifTypeIcon.setImageTintList(ColorStateList.valueOf(indigo));
            holder.tvNotifCategory.setTextColor(indigo);
        } else {
            holder.flNotifIconBg.setBackgroundResource(R.drawable.bg_notif_icon_circle);
            holder.ivNotifTypeIcon.setImageResource(R.drawable.ic_biz_layers);
            int accent = ContextCompat.getColor(holder.itemView.getContext(), R.color.app_dialog_accent);
            int categoryBlue = ContextCompat.getColor(holder.itemView.getContext(), R.color.traveller_badge_blue_text);
            holder.ivNotifTypeIcon.setImageTintList(ColorStateList.valueOf(accent));
            holder.tvNotifCategory.setTextColor(categoryBlue);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View rootNotifCard;
        final View viewLeftAccent;
        final FrameLayout flNotifIconBg;
        final ImageView ivNotifTypeIcon;
        final TextView tvNotifCategory;
        final TextView tvNotifTime;
        final TextView tvNotifTitle;
        final TextView tvNotifMessage;
        final TextView tvNotifBranch;
        final View viewUnreadDot;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            rootNotifCard = itemView.findViewById(R.id.rootNotifCard);
            viewLeftAccent = itemView.findViewById(R.id.viewLeftAccent);
            flNotifIconBg = itemView.findViewById(R.id.flNotifIconBg);
            ivNotifTypeIcon = itemView.findViewById(R.id.ivNotifTypeIcon);
            tvNotifCategory = itemView.findViewById(R.id.tvNotifCategory);
            tvNotifTime = itemView.findViewById(R.id.tvNotifTime);
            tvNotifTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvNotifMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvNotifBranch = itemView.findViewById(R.id.tvNotifBranch);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
        }
    }
}
