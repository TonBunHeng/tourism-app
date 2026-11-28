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
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.example.smarttourismapp.utils.ThemeManager;
import com.google.android.material.materialswitch.MaterialSwitch;

public class BusinessProfileFragment extends Fragment {

    private TextView tvSummaryBusinessName;
    private TextView tvSummaryLocation;
    private TextView tvSettingHoursValue;
    private TextView tvSettingCurrencyValue;
    private TextView tvProfileNotifBadge;
    private TextView tvNotificationStatus;
    private TextView tvBizAppearanceValue;
    private MaterialSwitch switchAutoAcceptOrders;
    private MaterialSwitch switchAutoFlagReviews;

    private boolean bindingSwitches = false;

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

        tvSummaryBusinessName = view.findViewById(R.id.tvSummaryBusinessName);
        tvSummaryLocation = view.findViewById(R.id.tvSummaryLocation);
        tvSettingHoursValue = view.findViewById(R.id.tvSettingHoursValue);
        tvSettingCurrencyValue = view.findViewById(R.id.tvSettingCurrencyValue);
        tvProfileNotifBadge = view.findViewById(R.id.tvProfileNotifBadge);
        tvNotificationStatus = view.findViewById(R.id.tvNotificationStatus);
        tvBizAppearanceValue = view.findViewById(R.id.tvBizAppearanceValue);

        View btnProfileQuickSettings = view.findViewById(R.id.btnProfileQuickSettings);
        View btnManageBusinessSettings = view.findViewById(R.id.btnManageBusinessSettings);
        View rowBusinessProfileHours = view.findViewById(R.id.rowBusinessProfileHours);
        View rowSettlementCurrency = view.findViewById(R.id.rowSettlementCurrency);
        switchAutoAcceptOrders = view.findViewById(R.id.switchAutoAcceptOrders);
        switchAutoFlagReviews = view.findViewById(R.id.switchAutoFlagReviews);

        View rowNotificationCenter = view.findViewById(R.id.rowNotificationCenter);
        View rowTeamManagement = view.findViewById(R.id.rowTeamManagement);
        View rowBranchDirectory = view.findViewById(R.id.rowBranchDirectory);
        View rowPayoutsBilling = view.findViewById(R.id.rowPayoutsBilling);
        View rowBusinessNotifications = view.findViewById(R.id.rowBusinessNotifications);
        View rowBizAppearance = view.findViewById(R.id.rowBizAppearance);
        View rowSecurityAccess = view.findViewById(R.id.rowSecurityAccess);
        View rowOwnerSupport = view.findViewById(R.id.rowOwnerSupport);
        View tvSignOut = view.findViewById(R.id.tvSignOut);

        BusinessRepository repo = BusinessRepository.getInstance();

        switchAutoAcceptOrders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (bindingSwitches) {
                return;
            }
            repo.setAutoAcceptOrders(requireContext(), isChecked);
            Toast.makeText(
                    requireContext(),
                    isChecked ? "Auto-accept orders enabled" : "Manual order confirmation enabled",
                    Toast.LENGTH_SHORT
            ).show();
        });

        switchAutoFlagReviews.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (bindingSwitches) {
                return;
            }
            repo.setAutoFlagReviews(requireContext(), isChecked);
            Toast.makeText(
                    requireContext(),
                    isChecked ? "Low ratings (<3.0★) auto-flagged" : "Auto-flagging disabled",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // Navigate to dedicated screens on profile actions
        btnProfileQuickSettings.setOnClickListener(v -> openSubScreen(new BusinessSettingsFragment(), "BIZ_SETTINGS"));
        btnManageBusinessSettings.setOnClickListener(v -> openSubScreen(new BusinessSettingsFragment(), "BIZ_SETTINGS"));
        rowBusinessProfileHours.setOnClickListener(v -> openSubScreen(new BusinessSettingsFragment(), "BIZ_SETTINGS"));

        rowSettlementCurrency.setOnClickListener(v -> openSubScreen(new BusinessPayoutsFragment(), "BIZ_PAYOUTS"));
        rowNotificationCenter.setOnClickListener(v -> openSubScreen(new BusinessNotificationFragment(), "BIZ_NOTIFICATIONS"));
        rowTeamManagement.setOnClickListener(v -> openSubScreen(new BusinessTeamFragment(), "BIZ_TEAM"));
        rowBranchDirectory.setOnClickListener(v -> openSubScreen(new BusinessBranchesFragment(), "BIZ_BRANCHES"));
        rowPayoutsBilling.setOnClickListener(v -> openSubScreen(new BusinessPayoutsFragment(), "BIZ_PAYOUTS"));
        rowSecurityAccess.setOnClickListener(v -> openSubScreen(new BusinessSecurityFragment(), "BIZ_SECURITY"));
        rowOwnerSupport.setOnClickListener(v -> openSubScreen(new BusinessSupportFragment(), "BIZ_SUPPORT"));

        rowBusinessNotifications.setOnClickListener(v -> {
            boolean next = !repo.isNotificationsEnabled(requireContext());
            repo.setNotificationsEnabled(requireContext(), next);
            bindDynamicValues();
            Toast.makeText(
                    requireContext(),
                    next ? "Business notifications enabled" : "Business notifications muted",
                    Toast.LENGTH_SHORT
            ).show();
        });

        if (rowBizAppearance != null) {
            rowBizAppearance.setOnClickListener(v -> showAppearancePicker());
        }

        tvSignOut.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_lock,
                        "SIGN OUT",
                        "Sign out of Business Account?",
                        "You will return to the sign-in screen for Alex Morgan's business workspace.",
                        null,
                        "Sign out",
                        () -> {
                            Intent intent = new Intent(requireContext(), SignInActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        },
                        "Cancel",
                        true
                )
        );

        bindDynamicValues();
    }

    @Override
    public void onResume() {
        super.onResume();
        bindDynamicValues();
    }

    private void showAppearancePicker() {
        final String[] modes = new String[]{
                ThemeManager.MODE_LIGHT,
                ThemeManager.MODE_DARK,
                ThemeManager.MODE_SYSTEM
        };
        final String[] subtitles = new String[]{
                "Crisp bright surfaces for daytime operations",
                "Easy on eyes in low-light environments",
                "Automatically match device theme"
        };
        String current = new ProfilePreferences(requireContext()).getAppearance();
        int checkedIndex = 0;
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.profile_menu_appearance_title),
                getString(R.string.profile_menu_appearance_subtitle),
                modes,
                subtitles,
                checkedIndex,
                index -> {
                    String chosen = modes[index];
                    if (tvBizAppearanceValue != null) {
                        tvBizAppearanceValue.setText(chosen);
                    }
                    ThemeManager.setThemeMode(requireContext(), chosen);
                    Toast.makeText(requireContext(), "Appearance set to " + chosen, Toast.LENGTH_SHORT).show();
                }
        );
    }

    private void openSubScreen(@NonNull Fragment fragment, @NonNull String tag) {
        if (getActivity() instanceof BusinessMainActivity) {
            ((BusinessMainActivity) getActivity()).openSubScreen(fragment, tag);
        }
    }

    private void bindDynamicValues() {
        if (getContext() == null) {
            return;
        }
        BusinessRepository repo = BusinessRepository.getInstance();
        tvSummaryBusinessName.setText(repo.getBusinessName(requireContext()));
        tvSummaryLocation.setText(repo.getLocation(requireContext()));
        tvSettingHoursValue.setText(
                repo.getBusinessName(requireContext()) + " · " + repo.getOperatingHours(requireContext())
        );
        tvSettingCurrencyValue.setText(repo.getCurrency(requireContext()) + " • KHQR & Card");

        if (tvBizAppearanceValue != null) {
            tvBizAppearanceValue.setText(new ProfilePreferences(requireContext()).getAppearance());
        }

        bindingSwitches = true;
        switchAutoAcceptOrders.setChecked(repo.isAutoAcceptOrders(requireContext()));
        switchAutoFlagReviews.setChecked(repo.isAutoFlagReviews(requireContext()));
        bindingSwitches = false;

        boolean notifEnabled = repo.isNotificationsEnabled(requireContext());
        tvNotificationStatus.setText(notifEnabled ? "On" : "Off");

        int unread = repo.getUnreadNotificationCount();
        if (unread > 0) {
            tvProfileNotifBadge.setVisibility(View.VISIBLE);
            tvProfileNotifBadge.setText(unread + " New");
        } else {
            tvProfileNotifBadge.setVisibility(View.GONE);
        }
    }
}
