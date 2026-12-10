package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.response.SupportTicketDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessSupportTicketAdapter extends RecyclerView.Adapter<BusinessSupportTicketAdapter.ViewHolder> {

    public interface OnTicketClickListener {
        void onTicketClicked(SupportTicketDto ticket);
    }

    private final List<SupportTicketDto> items = new ArrayList<>();
    private final OnTicketClickListener listener;

    public BusinessSupportTicketAdapter(OnTicketClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<SupportTicketDto> list) {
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
                .inflate(R.layout.item_business_support_ticket, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SupportTicketDto item = items.get(position);
        Context context = holder.itemView.getContext();

        String category = item.getCategory() != null && !item.getCategory().isEmpty()
                ? item.getCategory()
                : context.getString(R.string.biz_ticket_category_fallback);
        holder.tvTicketCode.setText(context.getString(R.string.biz_ticket_code_fmt, item.getTicketCode(), category));
        holder.tvTicketSubject.setText(item.getSubject() != null ? item.getSubject() : context.getString(R.string.biz_support_ticket_fallback));
        holder.tvTicketMessage.setText(item.getMessage() != null ? item.getMessage() : "");

        String status = item.getStatus();
        holder.tvTicketStatus.setText(status);
        boolean resolvedOrOpen = status.toLowerCase(Locale.US).contains("open")
                || status.toLowerCase(Locale.US).contains("resolved");
        holder.tvTicketStatus.setBackgroundResource(
                resolvedOrOpen ? R.drawable.bg_biz_badge_success : R.drawable.bg_profile_pill_tag
        );
        holder.tvTicketStatus.setTextColor(ContextCompat.getColor(
                context,
                resolvedOrOpen ? R.color.biz_growth_text : R.color.app_dialog_accent
        ));

        String date = item.getCreatedAt() != null && !item.getCreatedAt().isEmpty()
                ? item.getCreatedAt()
                : context.getString(R.string.biz_recent);
        if (date.length() >= 10 && date.contains("T")) {
            date = date.substring(0, 10);
        }
        holder.tvTicketDate.setText(context.getString(R.string.biz_ticket_date_sla, date, item.getResponseSla()));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTicketClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTicketCode;
        final TextView tvTicketStatus;
        final TextView tvTicketSubject;
        final TextView tvTicketMessage;
        final TextView tvTicketDate;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTicketCode = itemView.findViewById(R.id.tvTicketCode);
            tvTicketStatus = itemView.findViewById(R.id.tvTicketStatus);
            tvTicketSubject = itemView.findViewById(R.id.tvTicketSubject);
            tvTicketMessage = itemView.findViewById(R.id.tvTicketMessage);
            tvTicketDate = itemView.findViewById(R.id.tvTicketDate);
        }
    }
}
