package com.example.smarttourismapp.ui.business;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.UserUiHelper;
import com.google.android.material.materialswitch.MaterialSwitch;

public class BusinessSecurityFragment extends Fragment {

    public BusinessSecurityFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_security, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        BusinessRepository repo = BusinessRepository.getInstance();

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        MaterialSwitch switchTwoFactor = view.findViewById(R.id.switchTwoFactor);
        MaterialSwitch switchBiometricLock = view.findViewById(R.id.switchBiometricLock);
        View rowResetPassword = view.findViewById(R.id.rowResetOwnerPassword);

        switchTwoFactor.setChecked(repo.isTwoFactorEnabled(requireContext()));
        switchBiometricLock.setChecked(repo.isBiometricLockEnabled(requireContext()));

        switchTwoFactor.setOnCheckedChangeListener((buttonView, isChecked) -> {
            repo.setTwoFactorEnabled(requireContext(), isChecked);
            ActionMessage.showInfo(
                    this,
                    getString(isChecked ? R.string.biz_toast_2fa_enabled : R.string.biz_toast_2fa_disabled)
            );
        });

        switchBiometricLock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            repo.setBiometricLockEnabled(requireContext(), isChecked);
            ActionMessage.showInfo(
                    this,
                    getString(isChecked ? R.string.biz_toast_biometric_enabled : R.string.biz_toast_biometric_disabled)
            );
        });

        rowResetPassword.setOnClickListener(v -> handleOwnerPasswordUpdate());
    }

    private void handleOwnerPasswordUpdate() {
        SessionManager session = SessionManager.getInstance(requireContext());
        if (!session.isLoggedIn()) {
            User user = session.getUser();
            String ownerName = UserUiHelper.getDisplayName(requireContext());
            String email = (user != null && user.getEmail() != null && !user.getEmail().isEmpty())
                    ? user.getEmail()
                    : getString(R.string.biz_security_not_signed_in);
            BusinessModernDialog.showInfoDialog(
                    requireContext(),
                    R.drawable.ic_biz_lock,
                    getString(R.string.biz_dialog_pwd_reset_title),
                    getString(R.string.biz_dialog_pwd_reset_subtitle),
                    getString(R.string.biz_security_sign_in_prompt, ownerName),
                    new String[]{getString(R.string.biz_detail_email, email)},
                    getString(R.string.common_btn_sign_in),
                    () -> startActivity(new Intent(requireContext(), SignInActivity.class)),
                    getString(R.string.common_cancel),
                    false
            );
            return;
        }

        ModernDialog.showChangePasswordSheet(requireContext(), (currentPassword, newPassword, confirmPassword) ->
                new AuthRepository(requireContext()).updatePassword(
                        currentPassword,
                        newPassword,
                        confirmPassword,
                        new AuthRepository.AuthCallback<>() {
                            @Override
                            public void onSuccess(String message) {
                                if (!isAdded()) return;
                                ActionMessage.showSuccess(BusinessSecurityFragment.this, message);
                            }

                            @Override
                            public void onError(String message) {
                                if (!isAdded()) return;
                                ActionMessage.showError(
                                        BusinessSecurityFragment.this,
                                        getString(R.string.biz_dialog_pwd_reset_title),
                                        message
                                );
                            }
                        }
                )
        );
    }
}
