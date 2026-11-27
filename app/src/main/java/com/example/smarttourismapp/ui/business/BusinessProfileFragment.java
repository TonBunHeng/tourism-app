package com.example.smarttourismapp.ui.business;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.auth.SignInActivity;

public class BusinessProfileFragment extends Fragment {

    private boolean notificationsEnabled = true;

    public BusinessProfileFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnProfileQuickSettings = view.findViewById(R.id.btnProfileQuickSettings);
        View btnManageBusinessSettings = view.findViewById(R.id.btnManageBusinessSettings);
        View rowTeamManagement = view.findViewById(R.id.rowTeamManagement);
        View rowBusinessNotifications = view.findViewById(R.id.rowBusinessNotifications);
        TextView tvNotificationStatus = view.findViewById(R.id.tvNotificationStatus);
        View rowSecurityAccess = view.findViewById(R.id.rowSecurityAccess);
        View rowOwnerSupport = view.findViewById(R.id.rowOwnerSupport);
        View tvSignOut = view.findViewById(R.id.tvSignOut);

        btnProfileQuickSettings.setOnClickListener(v -> showBusinessSettingsDialog());
        btnManageBusinessSettings.setOnClickListener(v -> showBusinessSettingsDialog());

        rowTeamManagement.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("Team Management (12 Active Staff)")
                        .setMessage("• Maya Chen — Shift Supervisor (Pub Street)\n• Sam Wilson — Logistics Lead (Warehouse A)\n• Dara Sok — Front Desk (Old Market)\n• +9 additional branch staff")
                        .setPositiveButton("Done", null)
                        .show()
        );

        rowBusinessNotifications.setOnClickListener(v -> {
            notificationsEnabled = !notificationsEnabled;
            tvNotificationStatus.setText(notificationsEnabled ? "On" : "Off");
            Toast.makeText(
                    requireContext(),
                    notificationsEnabled ? "Business notifications enabled" : "Business notifications muted",
                    Toast.LENGTH_SHORT
            ).show();
        });

        rowSecurityAccess.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("Security & Access")
                        .setMessage("Role: Owner & Founder (Full Access)\nTwo-Factor Auth: Enabled\nActive Locations: 4 Siem Reap Branches")
                        .setPositiveButton("OK", null)
                        .show()
        );

        rowOwnerSupport.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("Owner Support")
                        .setMessage("Need help with branch payouts, staff permissions, or order disputes?\n\nPriority Owner Desk: +855 63 960 400\nEmail: owners@smarttourism.kh")
                        .setPositiveButton("OK", null)
                        .show()
        );

        tvSignOut.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("Sign out")
                        .setMessage("Are you sure you want to sign out of Alex Morgan's Business Account?")
                        .setPositiveButton("Sign out", (dialog, which) -> {
                            Intent intent = new Intent(requireContext(), SignInActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        })
                        .setNegativeButton("Cancel", null)
                        .show()
        );
    }

    private void showBusinessSettingsDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Manage Business Settings")
                .setMessage("Business Name: KH Tourism & Dining Group\nRegion: Siem Reap, Cambodia\nBranches: Pub Street, Old Market, Wat Bo, Warehouse A\nCurrency: USD ($)")
                .setPositiveButton("Save", (d, w) ->
                        Toast.makeText(requireContext(), "Business settings up to date", Toast.LENGTH_SHORT).show()
                )
                .setNegativeButton("Close", null)
                .show();
    }
}
