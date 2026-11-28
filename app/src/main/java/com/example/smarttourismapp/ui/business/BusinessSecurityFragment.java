package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.BusinessRepository;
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
            Toast.makeText(
                    requireContext(),
                    getString(isChecked ? R.string.biz_toast_2fa_enabled : R.string.biz_toast_2fa_disabled),
                    Toast.LENGTH_SHORT
            ).show();
        });

        switchBiometricLock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            repo.setBiometricLockEnabled(requireContext(), isChecked);
            Toast.makeText(
                    requireContext(),
                    getString(isChecked ? R.string.biz_toast_biometric_enabled : R.string.biz_toast_biometric_disabled),
                    Toast.LENGTH_SHORT
            ).show();
        });

        rowResetPassword.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_lock,
                        getString(R.string.biz_dialog_pwd_reset_title),
                        getString(R.string.biz_dialog_pwd_reset_subtitle),
                        getString(R.string.biz_dialog_pwd_reset_msg, "Alex Morgan"),
                        new String[]{"Email: alex.morgan@smarttourism.kh"},
                        getString(R.string.common_send_link),
                        () -> Toast.makeText(requireContext(), R.string.biz_toast_pwd_link_sent, Toast.LENGTH_SHORT).show(),
                        getString(R.string.common_cancel),
                        false
                )
        );
    }
}
