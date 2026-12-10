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
import com.example.smarttourismapp.data.remote.response.BusinessTeamDto;

import java.util.ArrayList;
import java.util.List;

public class BusinessTeamAdapter extends RecyclerView.Adapter<BusinessTeamAdapter.ViewHolder> {

    public interface OnStaffClickListener {
        void onStaffClicked(BusinessTeamDto.StaffMemberDto staff);
    }

    private final List<BusinessTeamDto.StaffMemberDto> items = new ArrayList<>();
    private final OnStaffClickListener listener;

    public BusinessTeamAdapter(OnStaffClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<BusinessTeamDto.StaffMemberDto> list) {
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
                .inflate(R.layout.item_business_team, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BusinessTeamDto.StaffMemberDto item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvStaffInitials.setText(item.getInitials());
        holder.tvStaffName.setText(item.getName() != null ? item.getName() : context.getString(R.string.biz_staff_member_fallback));

        String role = item.getRole() != null ? item.getRole() : context.getString(R.string.biz_staff_role_fallback);
        String branch = item.getBranchName() != null ? item.getBranchName() : context.getString(R.string.biz_main_branch);
        holder.tvStaffRoleBranch.setText(context.getString(R.string.fmt_bullet_pair, role, branch));

        boolean even = position % 2 == 0;
        holder.tvStaffInitials.setBackgroundResource(
                even ? R.drawable.bg_biz_avatar_soft_blue : R.drawable.bg_biz_avatar_soft_lavender
        );
        holder.tvStaffInitials.setTextColor(ContextCompat.getColor(
                context,
                even ? R.color.app_dialog_accent : R.color.traveller_text_dark
        ));

        boolean onShift = item.isOnShift();
        String statusText = item.getStatus() != null && !item.getStatus().isEmpty()
                ? item.getStatus()
                : context.getString(onShift ? R.string.biz_staff_status_on_shift : R.string.biz_staff_status_scheduled);
        holder.tvStaffStatus.setText(statusText);
        holder.tvStaffStatus.setBackgroundResource(
                onShift ? R.drawable.bg_biz_badge_success : R.drawable.bg_profile_pill_tag
        );
        holder.tvStaffStatus.setTextColor(ContextCompat.getColor(
                context,
                onShift ? R.color.biz_growth_text : R.color.app_dialog_accent
        ));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onStaffClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvStaffInitials;
        final TextView tvStaffName;
        final TextView tvStaffRoleBranch;
        final TextView tvStaffStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStaffInitials = itemView.findViewById(R.id.tvStaffInitials);
            tvStaffName = itemView.findViewById(R.id.tvStaffName);
            tvStaffRoleBranch = itemView.findViewById(R.id.tvStaffRoleBranch);
            tvStaffStatus = itemView.findViewById(R.id.tvStaffStatus);
        }
    }
}
