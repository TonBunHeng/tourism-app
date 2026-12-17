package com.example.smarttourismapp.ui.business;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.BusinessBookingStatsDto;
import com.example.smarttourismapp.data.remote.response.BusinessProfileData;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.business.owner.OwnerBusinessesFragment;
import com.example.smarttourismapp.ui.business.owner.OwnerFinanceFragment;
import com.example.smarttourismapp.ui.business.owner.OwnerStaffFragment;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.example.smarttourismapp.utils.MultipartImageHelper;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.example.smarttourismapp.utils.ThemeManager;
import com.example.smarttourismapp.utils.UserUiHelper;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BusinessProfileFragment extends Fragment {

    private ImageView ivOwnerAvatar;
    private TextView tvOwnerName;
    private TextView tvSummaryBusinessName;
    private TextView tvOwnerRole;
    private TextView tvSummaryLocation;
    private TextView tvOwnerBio;
    private TextView tvStatStaffVal;
    private TextView tvStatStaffLbl;
    private TextView tvStatLocationsVal;
    private TextView tvStatRevenueVal;
    private TextView tvSettingHoursValue;
    private TextView tvSettingCurrencyValue;
    private TextView tvProfileNotifBadge;
    private View viewProfileNotifDot;
    private TextView tvNotificationStatus;
    private TextView tvBizLanguageValue;
    private TextView tvBizAppearanceValue;
    private MaterialSwitch switchAutoAcceptOrders;
    private MaterialSwitch switchAutoFlagReviews;

    private boolean bindingSwitches = false;
    private BusinessProfileData remoteProfile;
    private BusinessBookingStatsDto remoteStats;
    private int remoteUnreadCount = 0;

    private Uri pendingCameraUri;
    private ActivityResultLauncher<String> pickGalleryLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;

    public BusinessProfileFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickGalleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::handleSelectedAvatarUri
        );
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && pendingCameraUri != null) {
                        handleSelectedAvatarUri(pendingCameraUri);
                    }
                }
        );
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        launchCameraCapture();
                    } else if (getContext() != null) {
                        Toast.makeText(getContext(), R.string.biz_photo_camera_permission, Toast.LENGTH_SHORT).show();
                    }
                }
        );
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

        ivOwnerAvatar = view.findViewById(R.id.ivOwnerAvatar);
        tvOwnerName = view.findViewById(R.id.tvOwnerName);
        tvSummaryBusinessName = view.findViewById(R.id.tvSummaryBusinessName);
        tvOwnerRole = view.findViewById(R.id.tvOwnerRole);
        tvSummaryLocation = view.findViewById(R.id.tvSummaryLocation);
        tvOwnerBio = view.findViewById(R.id.tvOwnerBio);
        tvStatStaffVal = view.findViewById(R.id.tvStatStaffVal);
        tvStatStaffLbl = view.findViewById(R.id.tvStatStaffLbl);
        tvStatLocationsVal = view.findViewById(R.id.tvStatLocationsVal);
        tvStatRevenueVal = view.findViewById(R.id.tvStatRevenueVal);
        tvSettingHoursValue = view.findViewById(R.id.tvSettingHoursValue);
        tvSettingCurrencyValue = view.findViewById(R.id.tvSettingCurrencyValue);
        tvProfileNotifBadge = view.findViewById(R.id.tvProfileNotifBadge);
        viewProfileNotifDot = view.findViewById(R.id.viewProfileNotifDot);
        tvNotificationStatus = view.findViewById(R.id.tvNotificationStatus);
        tvBizLanguageValue = view.findViewById(R.id.tvBizLanguageValue);
        tvBizAppearanceValue = view.findViewById(R.id.tvBizAppearanceValue);

        View btnProfileNotifications = view.findViewById(R.id.btnProfileNotifications);
        View btnProfileQuickSettings = view.findViewById(R.id.btnProfileQuickSettings);
        View btnManageBusinessSettings = view.findViewById(R.id.btnManageBusinessSettings);
        View rowBusinessProfileHours = view.findViewById(R.id.rowBusinessProfileHours);
        View rowSettlementCurrency = view.findViewById(R.id.rowSettlementCurrency);
        switchAutoAcceptOrders = view.findViewById(R.id.switchAutoAcceptOrders);
        switchAutoFlagReviews = view.findViewById(R.id.switchAutoFlagReviews);

        View rowOwnerAccountInfo = view.findViewById(R.id.rowOwnerAccountInfo);
        View rowNotificationCenter = view.findViewById(R.id.rowNotificationCenter);
        View rowTeamManagement = view.findViewById(R.id.rowTeamManagement);
        View rowBranchDirectory = view.findViewById(R.id.rowBranchDirectory);
        View rowPayoutsBilling = view.findViewById(R.id.rowPayoutsBilling);
        View rowBusinessNotifications = view.findViewById(R.id.rowBusinessNotifications);
        View rowBizLanguage = view.findViewById(R.id.rowBizLanguage);
        View rowBizAppearance = view.findViewById(R.id.rowBizAppearance);
        View rowSecurityAccess = view.findViewById(R.id.rowSecurityAccess);
        View rowOwnerSupport = view.findViewById(R.id.rowOwnerSupport);
        View rowBizAbout = view.findViewById(R.id.rowBizAbout);
        View cardSignOut = view.findViewById(R.id.cardSignOut);

        ivOwnerAvatar.setOnClickListener(v -> showAvatarPicker());

        getParentFragmentManager().setFragmentResultListener(
                BusinessOwnerEditProfileFragment.RESULT_OWNER_PROFILE_UPDATED,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    bindDynamicValues();
                    fetchBusinessProfileData();
                }
        );

        BusinessRepository repo = BusinessRepository.getInstance();

        switchAutoAcceptOrders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (bindingSwitches) {
                return;
            }
            repo.setAutoAcceptOrders(requireContext(), isChecked);
            ActionMessage.showInfo(
                    this,
                    getString(isChecked ? R.string.biz_toast_auto_accept_on : R.string.biz_toast_auto_accept_off)
            );
        });

        switchAutoFlagReviews.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (bindingSwitches) {
                return;
            }
            repo.setAutoFlagReviews(requireContext(), isChecked);
            ActionMessage.showInfo(
                    this,
                    getString(isChecked ? R.string.biz_toast_auto_flag_on : R.string.biz_toast_auto_flag_off)
            );
        });

        if (btnProfileNotifications != null) {
            btnProfileNotifications.setOnClickListener(v -> openSubScreen(new BusinessNotificationFragment(), "BIZ_NOTIFICATIONS"));
        }
        btnProfileQuickSettings.setOnClickListener(v -> openSubScreen(new BusinessSettingsFragment(), "BIZ_SETTINGS"));
        // Business details, hours, photos etc. live on the server: manage them per business.
        btnManageBusinessSettings.setOnClickListener(v -> openSubScreen(new OwnerBusinessesFragment(), "OWNER_BUSINESSES"));
        rowBusinessProfileHours.setOnClickListener(v -> openSubScreen(new OwnerBusinessesFragment(), "OWNER_BUSINESSES"));

        if (rowOwnerAccountInfo != null) {
            rowOwnerAccountInfo.setOnClickListener(v -> openSubScreen(new BusinessOwnerEditProfileFragment(), "BIZ_EDIT_PROFILE"));
        }
        rowSettlementCurrency.setOnClickListener(v -> openSubScreen(new OwnerFinanceFragment(), "OWNER_FINANCE"));
        rowNotificationCenter.setOnClickListener(v -> openSubScreen(new BusinessNotificationFragment(), "BIZ_NOTIFICATIONS"));
        rowTeamManagement.setOnClickListener(v -> openSubScreen(new OwnerStaffFragment(), "OWNER_STAFF"));
        rowBranchDirectory.setOnClickListener(v -> openSubScreen(new OwnerBusinessesFragment(), "OWNER_BUSINESSES"));
        rowPayoutsBilling.setOnClickListener(v -> openSubScreen(new OwnerFinanceFragment(), "OWNER_FINANCE"));
        rowSecurityAccess.setOnClickListener(v -> openSubScreen(new BusinessSecurityFragment(), "BIZ_SECURITY"));
        rowOwnerSupport.setOnClickListener(v -> openSubScreen(new BusinessSupportFragment(), "BIZ_SUPPORT"));

        rowBusinessNotifications.setOnClickListener(v -> {
            boolean next = !repo.isNotificationsEnabled(requireContext());
            repo.setNotificationsEnabled(requireContext(), next);
            bindDynamicValues();
            ActionMessage.showInfo(
                    this,
                    getString(next ? R.string.biz_toast_notif_enabled : R.string.biz_toast_notif_muted)
            );
        });

        if (rowBizLanguage != null) {
            rowBizLanguage.setOnClickListener(v -> showLanguagePicker());
        }

        if (rowBizAppearance != null) {
            rowBizAppearance.setOnClickListener(v -> showAppearancePicker());
        }

        if (rowBizAbout != null) {
            rowBizAbout.setOnClickListener(v -> showAboutDialog());
        }

        if (cardSignOut != null) {
            cardSignOut.setOnClickListener(v -> {
                if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
                    Intent intent = new Intent(requireContext(), SignInActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    return;
                }
                String ownerDisplay = UserUiHelper.getDisplayName(requireContext());
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_profile_logout,
                        getString(R.string.dialog_sign_out_title),
                        getString(R.string.settings_sign_out),
                        getString(R.string.biz_dialog_sign_out_msg, ownerDisplay),
                        null,
                        getString(R.string.settings_sign_out),
                        () -> new AuthRepository(requireContext()).logout(() -> {
                            if (!isAdded()) {
                                return;
                            }
                            Intent intent = new Intent(requireContext(), SignInActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            ActionMessage.putPendingInfo(
                                    intent,
                                    getString(R.string.auth_msg_signed_out_title),
                                    getString(R.string.auth_msg_signed_out_business)
                            );
                            startActivity(intent);
                        }),
                        getString(R.string.common_cancel),
                        true
                );
            });
        }

        SessionManager.getInstance(requireContext())
                .getUserLiveData()
                .observe(getViewLifecycleOwner(), user -> bindDynamicValues());

        RealtimeSyncBus.getInstance()
                .getUnreadNotificationsCount()
                .observe(getViewLifecycleOwner(), count -> {
                    remoteUnreadCount = count != null ? count : 0;
                    updateNotificationBadges();
                });

        final long[] seenBizVersion = {
                RealtimeSyncBus.getInstance().getBusinessVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getBusinessVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getBusinessVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenBizVersion[0]) {
                        seenBizVersion[0] = version;
                        fetchBusinessProfileData();
                    }
                });

        bindDynamicValues();
        fetchBusinessProfileData();
    }

    @Override
    public void onResume() {
        super.onResume();
        bindDynamicValues();
    }

    private void showAvatarPicker() {
        String[] options = new String[]{
                getString(R.string.biz_photo_take_camera),
                getString(R.string.biz_photo_choose_gallery),
                getString(R.string.biz_edit_owner_profile)
        };
        String[] subs = new String[]{
                getString(R.string.biz_owner_photo_capture_sub),
                getString(R.string.biz_photo_gallery_sub),
                getString(R.string.biz_edit_owner_profile_sub)
        };
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.biz_profile_photo_title),
                getString(R.string.biz_profile_photo_sub),
                options,
                subs,
                1,
                index -> {
                    if (index == 0) {
                        ensureCameraAndLaunch();
                    } else if (index == 1) {
                        pickGalleryLauncher.launch("image/*");
                    } else {
                        openSubScreen(new BusinessOwnerEditProfileFragment(), "BIZ_EDIT_PROFILE");
                    }
                }
        );
    }

    private void ensureCameraAndLaunch() {
        if (getContext() == null) {
            return;
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCameraCapture() {
        if (getContext() == null) {
            return;
        }
        try {
            pendingCameraUri = MultipartImageHelper.createCameraImageUri(requireContext(), "owner_cam");
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Toast.makeText(requireContext(), R.string.biz_photo_camera_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private void handleSelectedAvatarUri(@Nullable Uri uri) {
        if (uri == null || getContext() == null) {
            return;
        }
        MultipartImageHelper.prepareCompressedImageFileAsync(
                requireContext(),
                uri,
                "owner_avatar.jpg",
                true,
                compressed -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    if (compressed == null) {
                        Toast.makeText(requireContext(), R.string.biz_photo_load_failed, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    applySelectedAvatar(compressed);
                }
        );
    }

    private void applySelectedAvatar(@NonNull File compressed) {
        new ProfilePreferences(requireContext()).setPhotoUri(compressed.getAbsolutePath());
        ivOwnerAvatar.setImageURI(null);
        ivOwnerAvatar.setImageURI(Uri.fromFile(compressed));

        if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
            Toast.makeText(requireContext(), R.string.biz_profile_photo_saved_locally, Toast.LENGTH_SHORT).show();
            return;
        }

        new AuthRepository(requireContext()).uploadProfileAvatar(compressed, new AuthRepository.AuthCallback<>() {
            @Override
            public void onSuccess(User data) {
                if (!isAdded()) {
                    return;
                }
                bindDynamicValues();
                Toast.makeText(requireContext(), R.string.biz_profile_photo_uploaded, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(), getString(R.string.biz_saved_locally_reason, message), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchBusinessProfileData() {
        if (getContext() == null || !SessionManager.getInstance(requireContext()).isLoggedIn()) {
            return;
        }
        ApiClient.getApiService().getBusinessProfile().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessProfileData>> call,
                    @NonNull Response<ApiResponse<BusinessProfileData>> response
            ) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    remoteProfile = response.body().getData();
                    if (remoteProfile != null && remoteProfile.getUser() != null) {
                        SessionManager.getInstance(requireContext()).saveUser(remoteProfile.getUser());
                    }
                    bindDynamicValues();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessProfileData>> call, @NonNull Throwable t) {
            }
        });

        ApiClient.getApiService().getBusinessBookingStats().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessBookingStatsDto>> call,
                    @NonNull Response<ApiResponse<BusinessBookingStatsDto>> response
            ) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    remoteStats = response.body().getData();
                    bindDynamicValues();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessBookingStatsDto>> call, @NonNull Throwable t) {
            }
        });
    }

    private void showLanguagePicker() {
        final String[] languages = new String[]{"English", "ភាសាខ្មែរ"};
        final String[] subtitles = new String[]{
                getString(R.string.biz_lang_en_sub),
                getString(R.string.biz_lang_km_sub)
        };
        ProfilePreferences profilePrefs = new ProfilePreferences(requireContext());
        String current = profilePrefs.getLanguage();
        int checkedIndex = 0;
        for (int i = 0; i < languages.length; i++) {
            if (languages[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.profile_menu_language_title),
                getString(R.string.profile_menu_language_subtitle),
                languages,
                subtitles,
                checkedIndex,
                index -> {
                    String chosen = languages[index];
                    profilePrefs.setLanguage(chosen);
                    if (tvBizLanguageValue != null) {
                        tvBizLanguageValue.setText(chosen);
                    }
                    ActionMessage.showSuccess(this, getString(R.string.toast_language_set, chosen));
                    LocaleHelper.applyLanguage(requireContext(), chosen);
                }
        );
    }

    private void showAppearancePicker() {
        final String[] modes = new String[]{
                ThemeManager.MODE_LIGHT,
                ThemeManager.MODE_DARK,
                ThemeManager.MODE_SYSTEM
        };
        final String[] subtitles = getResources().getStringArray(R.array.biz_appearance_subs);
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
                    ActionMessage.showSuccess(this, getString(R.string.toast_appearance_set, chosen));
                }
        );
    }

    private void showAboutDialog() {
        BusinessModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_profile_info,
                getString(R.string.biz_dialog_about_title),
                getString(R.string.biz_menu_about),
                getString(R.string.biz_dialog_about_msg),
                new String[]{
                        getString(R.string.biz_about_edition),
                        getString(R.string.biz_version_label)
                },
                getString(R.string.common_ok),
                null,
                null,
                false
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
        ProfilePreferences profilePrefs = new ProfilePreferences(requireContext());
        User user = SessionManager.getInstance(requireContext()).getUser();
        UserUiHelper.bindBusinessAvatar(requireContext(), ivOwnerAvatar);

        if (user != null) {
            tvOwnerName.setText(user.getName() != null && !user.getName().isEmpty()
                    ? user.getName()
                    : getString(R.string.biz_owner_name));
            tvOwnerRole.setText(user.getEmail() != null && !user.getEmail().isEmpty()
                    ? user.getEmail()
                    : getString(R.string.biz_owner_role));
            if (user.getBio() != null && !user.getBio().trim().isEmpty()) {
                tvOwnerBio.setText(user.getBio().trim());
            }
        }

        String businessName = repo.getBusinessName(requireContext());
        String location = (user != null && user.getLocation() != null && !user.getLocation().trim().isEmpty())
                ? user.getLocation().trim()
                : repo.getLocation(requireContext());

        if (remoteProfile != null) {
            tvStatLocationsVal.setText(String.valueOf(remoteProfile.getBusinessesCount()));
            List<BusinessProfileData.BusinessItemDto> businesses = remoteProfile.getBusinesses();
            if (businesses != null && !businesses.isEmpty()) {
                BusinessProfileData.BusinessItemDto first = businesses.get(0);
                if (first.getName() != null && !first.getName().isEmpty()) {
                    businessName = first.getName();
                }
                if (first.getAddress() != null && !first.getAddress().isEmpty()) {
                    location = first.getAddress();
                }
            } else if (user != null && user.getName() != null && !user.getName().isEmpty()) {
                businessName = getString(R.string.biz_workspace_fmt, user.getName());
            }
        }

        if (remoteStats != null) {
            tvStatStaffVal.setText(String.valueOf(remoteStats.getTotalBookings()));
            tvStatStaffLbl.setText(R.string.biz_kpi_total_bookings);
            tvStatRevenueVal.setText(formatRevenueShort(remoteStats.getTotalRevenue()));
        }

        tvSummaryBusinessName.setText(businessName);
        tvSummaryLocation.setText(location);
        tvSettingHoursValue.setText(
                getString(R.string.fmt_dot_pair, businessName, repo.getOperatingHours(requireContext()))
        );
        tvSettingCurrencyValue.setText(getString(R.string.biz_currency_methods_fmt, repo.getCurrency(requireContext())));

        if (tvBizLanguageValue != null) {
            tvBizLanguageValue.setText(profilePrefs.getLanguage());
        }
        if (tvBizAppearanceValue != null) {
            tvBizAppearanceValue.setText(profilePrefs.getAppearance());
        }

        bindingSwitches = true;
        switchAutoAcceptOrders.setChecked(repo.isAutoAcceptOrders(requireContext()));
        switchAutoFlagReviews.setChecked(repo.isAutoFlagReviews(requireContext()));
        bindingSwitches = false;

        boolean notifEnabled = repo.isNotificationsEnabled(requireContext());
        tvNotificationStatus.setText(notifEnabled ? R.string.ix_state_on : R.string.ix_state_off);

        updateNotificationBadges();
    }

    private void updateNotificationBadges() {
        int localUnread = BusinessRepository.getInstance().getUnreadNotificationCount();
        int unread = Math.max(localUnread, remoteUnreadCount);
        if (tvProfileNotifBadge != null) {
            if (unread > 0) {
                tvProfileNotifBadge.setVisibility(View.VISIBLE);
                tvProfileNotifBadge.setText(getResources().getQuantityString(R.plurals.biz_new_count, unread, unread));
            } else {
                tvProfileNotifBadge.setVisibility(View.GONE);
            }
        }
        if (viewProfileNotifDot != null) {
            viewProfileNotifDot.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
        }
    }

    private String formatRevenueShort(double revenue) {
        if (revenue >= 1000.0) {
            return String.format(Locale.US, "$%.1fk", revenue / 1000.0);
        }
        return String.format(Locale.US, "$%.0f", revenue);
    }
}
