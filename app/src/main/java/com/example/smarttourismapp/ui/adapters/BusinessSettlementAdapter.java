package com.example.smarttourismapp.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.response.BusinessPayoutsDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessSettlementAdapter extends RecyclerView.Adapter<BusinessSettlementAdapter.ViewHolder> {

    public interface OnSettlementClickListener {
        void onSettlementClicked(BusinessPayoutsDto.SettlementItemDto settlement);
    }

    private final List<BusinessPayoutsDto.SettlementItemDto> items = new ArrayList<>();
    private final OnSettlementClickListener listener;
    private String currencyDisplay = "USD ($)";

    public BusinessSettlementAdapter(OnSettlementClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<BusinessPayoutsDto.SettlementItemDto> list, String currencyDisplay) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        if (currencyDisplay != null && !currencyDisplay.isEmpty()) {
            this.currencyDisplay = currencyDisplay;
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_business_settlement, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BusinessPayoutsDto.SettlementItemDto item = items.get(position);
        Context context = holder.itemView.getContext();
        holder.tvSettlementTitle.setText(item.getTitle() != null
                ? item.getTitle()
                : context.getString(R.string.biz_settlement_title_fallback));

        String datePart = item.getSettledAt() != null ? item.getSettledAt() : context.getString(R.string.biz_recent);
        String accountPart = item.getAccountLabel() != null ? item.getAccountLabel() : "ABA Business";
        holder.tvSettlementMeta.setText(context.getString(R.string.fmt_bullet_pair, datePart, accountPart));

        String itemCurrency = item.getCurrency() != null && !item.getCurrency().isEmpty()
                ? item.getCurrency()
                : currencyDisplay;
        boolean isKhr = itemCurrency.toUpperCase(Locale.US).contains("KHR");
        if (isKhr) {
            long khr = Math.round(item.getAmount() * 4100.0);
            holder.tvSettlementAmount.setText(String.format(Locale.US, "+%,d ៛", khr));
        } else {
            holder.tvSettlementAmount.setText(String.format(Locale.US, "+$%,.2f", item.getAmount()));
        }

        holder.viewSettlementDivider.setVisibility(position == items.size() - 1 ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSettlementClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvSettlementTitle;
        final TextView tvSettlementMeta;
        final TextView tvSettlementAmount;
        final View viewSettlementDivider;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSettlementTitle = itemView.findViewById(R.id.tvSettlementTitle);
            tvSettlementMeta = itemView.findViewById(R.id.tvSettlementMeta);
            tvSettlementAmount = itemView.findViewById(R.id.tvSettlementAmount);
            viewSettlementDivider = itemView.findViewById(R.id.viewSettlementDivider);
        }
    }
}
