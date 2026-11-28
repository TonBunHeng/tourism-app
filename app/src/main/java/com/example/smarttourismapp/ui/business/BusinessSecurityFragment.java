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
                    isChecked ? "Two-factor authentication enabled" : "Two-factor authentication disabled",
                    Toast.LENGTH_SHORT
            ).show();
        });

        switchBiometricLock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            repo.setBiometricLockEnabled(requireContext(), isChecked);
            Toast.makeText(
                    requireContext(),
                    isChecked ? "Biometric lock enabled" : "Biometric lock disabled",
                    Toast.LENGTH_SHORT
            ).show();
        });

        rowResetPassword.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_lock,
                        "PASSWORD RESET",
                        "Change Owner Password",
                        "We will send a secure verification link to Alex Morgan's registered owner email.",
                        new String[]{"Email: alex.morgan@smarttourism.kh"},
                        "Send Reset Link",
                        () -> Toast.makeText(requireContext(), "Password reset link sent", Toast.LENGTH_SHORT).show(),
                        "Cancel",
                        false
                )
        );
    }
}
