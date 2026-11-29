package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;

public class BusinessSupportFragment extends Fragment {

    public BusinessSupportFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_support, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NestedScrollView scrollView = view.findViewById(R.id.nestedSupportScroll);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollView);

        EditText etSubject = view.findViewById(R.id.etSupportSubject);
        EditText etMessage = view.findViewById(R.id.etSupportMessage);

        KeyboardUtils.attachFocusHighlight(etSubject, etSubject);
        KeyboardUtils.attachFocusHighlight(etMessage, etMessage);
        attachClearActivatedWatcher(etSubject);
        attachClearActivatedWatcher(etMessage);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etSubject);
            requireActivity().getSupportFragmentManager().popBackStack();
        });

        view.findViewById(R.id.btnSubmitSupportTicket).setOnClickListener(v -> {
            String subject = etSubject.getText().toString().trim();
            String message = etMessage.getText().toString().trim();

            EditText firstEmpty = null;
            if (subject.isEmpty()) {
                etSubject.setActivated(true);
                firstEmpty = etSubject;
            }
            if (message.isEmpty()) {
                etMessage.setActivated(true);
                if (firstEmpty == null) firstEmpty = etMessage;
            }

            if (firstEmpty != null) {
                EditText target = firstEmpty;
                target.requestFocus();
                scrollView.post(() -> KeyboardUtils.ensureViewVisible(scrollView, target));
                ActionMessage.showError(this, getString(R.string.auth_msg_validation_title), "Please enter a topic and message");
                return;
            }
            KeyboardUtils.hideKeyboard(etSubject);
            etSubject.setText("");
            etMessage.setText("");

            BusinessModernDialog.showInfoDialog(
                    requireContext(),
                    R.drawable.ic_biz_check_circle,
                    getString(R.string.biz_dialog_ticket_title),
                    getString(R.string.biz_dialog_ticket_subtitle),
                    getString(R.string.biz_dialog_ticket_msg),
                    new String[]{"Topic: " + subject, "Response SLA: Within 30 minutes"},
                    getString(R.string.common_done),
                    null,
                    null,
                    false
            );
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
}
