package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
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
import com.example.smarttourismapp.data.remote.response.NotificationDto;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class TravellerNotificationAdapter extends RecyclerView.Adapter<TravellerNotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClicked(NotificationDto notification, int position);

        /** Long-press (or the accessibility "Delete" action) asks to delete the notification. */
        default void onNotificationDeleteRequested(NotificationDto notification, int position) {
        }
    }

    private final List<NotificationDto> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public TravellerNotificationAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<NotificationDto> list) {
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
        NotificationDto item = items.get(position);
        Context context = holder.itemView.getContext();
        String categoryLabel = formatCategoryLabel(context, item.getCategory(), item.getType());
        holder.tvNotifCategory.setText(categoryLabel);
        holder.tvNotifTime.setText(context.getString(
                R.string.fmt_bullet_prefix, formatTimestamp(context, item.getCreatedAt())));
        holder.tvNotifTitle.setText(item.getTitle() != null ? item.getTitle() : context.getString(R.string.notif_title_fallback));
        holder.tvNotifMessage.setText(item.getDescription() != null ? item.getDescription() : "");
        holder.tvNotifBranch.setVisibility(View.GONE);

        boolean unread = !item.isRead();
        holder.viewLeftAccent.setVisibility(View.GONE);
        if (unread) {
            holder.rootNotifCard.setBackgroundResource(R.drawable.bg_notif_card_unread);
            holder.viewUnreadDot.setVisibility(View.VISIBLE);
            holder.tvNotifTitle.setAlpha(1.0f);
        } else {
            holder.rootNotifCard.setBackgroundResource(R.drawable.bg_notif_card);
            holder.viewUnreadDot.setVisibility(View.GONE);
            holder.tvNotifTitle.setAlpha(0.88f);
        }

        String lowerType = ((item.getCategory() != null ? item.getCategory() : "") + " "
                + (item.getType() != null ? item.getType() : "")).toLowerCase(Locale.US);

        if (lowerType.contains("booking") || lowerType.contains("trip")) {
            holder.flNotifIconBg.setBackgroundResource(R.drawable.bg_notif_icon_circle_booking);
            holder.ivNotifTypeIcon.setImageResource(R.drawable.ic_ferry);
            int blue = ContextCompat.getColor(holder.itemView.getContext(), R.color.notif_accent_blue);
            holder.ivNotifTypeIcon.setImageTintList(ColorStateList.valueOf(blue));
            holder.tvNotifCategory.setTextColor(blue);
        } else if (lowerType.contains("ai") || lowerType.contains("insight")) {
            holder.flNotifIconBg.setBackgroundResource(R.drawable.bg_notif_icon_circle_guide);
            holder.ivNotifTypeIcon.setImageResource(R.drawable.ic_ai_sparkle);
            int indigo = ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_notif_indigo);
            holder.ivNotifTypeIcon.setImageTintList(ColorStateList.valueOf(indigo));
            holder.tvNotifCategory.setTextColor(indigo);
        } else {
            holder.flNotifIconBg.setBackgroundResource(R.drawable.bg_notif_icon_circle_perk);
            holder.ivNotifTypeIcon.setImageResource(R.drawable.ic_bell);
            int amber = ContextCompat.getColor(holder.itemView.getContext(), R.color.biz_notif_amber);
            holder.ivNotifTypeIcon.setImageTintList(ColorStateList.valueOf(amber));
            holder.tvNotifCategory.setTextColor(amber);
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onNotificationClicked(item, pos);
            }
        });
        holder.itemView.setOnLongClickListener(v -> requestDelete(holder, item));
        androidx.core.view.ViewCompat.removeAccessibilityAction(holder.itemView, R.id.action_notification_delete);
        androidx.core.view.ViewCompat.replaceAccessibilityAction(holder.itemView,
                new androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                        R.id.action_notification_delete,
                        holder.itemView.getContext().getString(R.string.notif_delete_action)),
                holder.itemView.getContext().getString(R.string.notif_delete_action),
                (view, args) -> requestDelete(holder, item));
    }

    private boolean requestDelete(ViewHolder holder, NotificationDto item) {
        int pos = holder.getBindingAdapterPosition();
        if (listener == null || pos == RecyclerView.NO_POSITION) {
            return false;
        }
        listener.onNotificationDeleteRequested(item, pos);
        return true;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatCategoryLabel(Context context, String category, String type) {
        String raw = category != null && !category.trim().isEmpty() ? category.trim() : type;
        if (raw == null || raw.isEmpty()) {
            return context.getString(R.string.notif_category_fallback);
        }
        return raw.substring(0, 1).toUpperCase(Locale.US) + raw.substring(1).replace('_', ' ');
    }

    private String formatTimestamp(Context context, String createdAt) {
        if (createdAt == null || createdAt.trim().isEmpty()) {
            return context.getString(R.string.notif_time_recently);
        }
        String[] patterns = new String[]{
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ss"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.endsWith("'Z'")) {
                    parser.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                Date date = parser.parse(createdAt);
                if (date != null) {
                    return new SimpleDateFormat("MMM d, h:mm a", Locale.US).format(date);
                }
            } catch (ParseException ignored) {
            }
        }
        return createdAt.length() > 10 ? createdAt.substring(0, 10) : createdAt;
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
