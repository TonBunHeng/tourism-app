package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.materialswitch.MaterialSwitch;

public class BusinessSettingsFragment extends Fragment {

    private String selectedCurrency = "USD ($)";

    public BusinessSettingsFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NestedScrollView scrollView = view.findViewById(R.id.nestedSettingsScroll);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollView);

        View btnBack = view.findViewById(R.id.btnBack);
        EditText etBizName = view.findViewById(R.id.etSettingsBizName);
        EditText etBizHours = view.findViewById(R.id.etSettingsBizHours);
        EditText etBizLocation = view.findViewById(R.id.etSettingsBizLocation);
        TextView chipUsd = view.findViewById(R.id.chipCurrencyUsd);
        TextView chipKhr = view.findViewById(R.id.chipCurrencyKhr);
        MaterialSwitch switchAutoAccept = view.findViewById(R.id.switchSettingsAutoAccept);
        MaterialSwitch switchAutoFlag = view.findViewById(R.id.switchSettingsAutoFlag);
        MaterialSwitch switchNotifications = view.findViewById(R.id.switchSettingsNotifications);
        View btnSave = view.findViewById(R.id.btnSaveBusinessSettings);

        KeyboardUtils.attachFocusHighlight(etBizName, etBizName);
        KeyboardUtils.attachFocusHighlight(etBizHours, etBizHours);
        KeyboardUtils.attachFocusHighlight(etBizLocation, etBizLocation);
        attachClearActivatedWatcher(etBizName);
        attachClearActivatedWatcher(etBizHours);
        attachClearActivatedWatcher(etBizLocation);

        BusinessRepository repo = BusinessRepository.getInstance();
        etBizName.setText(repo.getBusinessName(requireContext()));
        etBizHours.setText(repo.getOperatingHours(requireContext()));
        etBizLocation.setText(repo.getLocation(requireContext()));
        selectedCurrency = repo.getCurrency(requireContext());
        updateCurrencyChips(chipUsd, chipKhr, selectedCurrency);

        switchAutoAccept.setChecked(repo.isAutoAcceptOrders(requireContext()));
        switchAutoFlag.setChecked(repo.isAutoFlagReviews(requireContext()));
        switchNotifications.setChecked(repo.isNotificationsEnabled(requireContext()));

        chipUsd.setOnClickListener(v -> {
            selectedCurrency = "USD ($)";
            updateCurrencyChips(chipUsd, chipKhr, selectedCurrency);
        });

        chipKhr.setOnClickListener(v -> {
            selectedCurrency = "KHR (៛)";
            updateCurrencyChips(chipUsd, chipKhr, selectedCurrency);
        });

        btnBack.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etBizName);
            requireActivity().getSupportFragmentManager().popBackStack();
        });

        btnSave.setOnClickListener(v -> {
            String name = etBizName.getText().toString().trim();
            String hours = etBizHours.getText().toString().trim();
            String location = etBizLocation.getText().toString().trim();

            EditText firstEmpty = null;
            if (name.isEmpty()) {
                etBizName.setActivated(true);
                firstEmpty = etBizName;
            }
            if (hours.isEmpty()) {
                etBizHours.setActivated(true);
                if (firstEmpty == null) firstEmpty = etBizHours;
            }
            if (location.isEmpty()) {
                etBizLocation.setActivated(true);
                if (firstEmpty == null) firstEmpty = etBizLocation;
            }

            if (firstEmpty != null) {
                EditText target = firstEmpty;
                target.requestFocus();
                scrollView.post(() -> KeyboardUtils.ensureViewVisible(scrollView, target));
                ActionMessage.showError(this, getString(R.string.auth_msg_validation_title), "Please complete all business fields");
                return;
            }

            repo.saveBusinessSettings(requireContext(), name, hours, location, selectedCurrency);
            repo.setAutoAcceptOrders(requireContext(), switchAutoAccept.isChecked());
            repo.setAutoFlagReviews(requireContext(), switchAutoFlag.isChecked());
            repo.setNotificationsEnabled(requireContext(), switchNotifications.isChecked());

            KeyboardUtils.hideKeyboard(etBizName);
            ActionMessage.showSuccess(this, getString(R.string.biz_toast_settings_saved));
            requireActivity().getSupportFragmentManager().popBackStack();
        });
    }

    private void attachClearActivatedWatcher(EditText editText) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                editText.setActivated(false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void updateCurrencyChips(TextView chipUsd, TextView chipKhr, String currency) {
        boolean isUsd = currency.startsWith("USD");
        int selectedColor = ContextCompat.getColor(requireContext(), R.color.app_dialog_accent);
        int unselectedColor = ContextCompat.getColor(requireContext(), R.color.app_text_secondary);

        chipUsd.setBackgroundResource(
                isUsd ? R.drawable.bg_biz_dialog_option_selected : R.drawable.bg_biz_dialog_option_unselected
        );
        chipUsd.setTextColor(isUsd ? selectedColor : unselectedColor);

        chipKhr.setBackgroundResource(
                !isUsd ? R.drawable.bg_biz_dialog_option_selected : R.drawable.bg_biz_dialog_option_unselected
        );
        chipKhr.setTextColor(!isUsd ? selectedColor : unselectedColor);
    }
}
