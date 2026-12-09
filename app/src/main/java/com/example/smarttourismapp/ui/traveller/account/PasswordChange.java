package com.example.smarttourismapp.ui.traveller.account;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;

/** The change-password sheet, shared by Settings and Privacy &amp; Security. */
public final class PasswordChange {

    private PasswordChange() {
    }

    public static void start(@NonNull Fragment host) {
        if (!SessionManager.getInstance(host.requireContext()).isLoggedIn()) {
            ModernDialog.showInfoDialog(
                    host.requireContext(),
                    R.drawable.ic_biz_lock,
                    host.getString(R.string.dialog_account_security_title),
                    host.getString(R.string.settings_change_password_title),
                    host.getString(R.string.parity_error_login_required),
                    null,
                    host.getString(R.string.common_btn_sign_in),
                    () -> host.startActivity(new Intent(host.requireContext(), SignInActivity.class)),
                    host.getString(R.string.common_cancel),
                    false
            );
            return;
        }
        ModernDialog.showChangePasswordSheet(host.requireContext(), (currentPassword, newPassword, confirmPassword) ->
                new AuthRepository(host.requireContext()).updatePassword(
                        currentPassword,
                        newPassword,
                        confirmPassword,
                        new AuthRepository.AuthCallback<>() {
                            @Override
                            public void onSuccess(String message) {
                                if (host.isAdded()) {
                                    ActionMessage.showSuccess(host, message);
                                }
                            }

                            @Override
                            public void onError(String message) {
                                if (host.isAdded()) {
                                    ActionMessage.showError(host,
                                            host.getString(R.string.settings_change_password_title), message);
                                }
                            }
                        }
                )
        );
    }
}
