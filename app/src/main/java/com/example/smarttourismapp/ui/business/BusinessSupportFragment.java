package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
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

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etSubject);
            requireActivity().getSupportFragmentManager().popBackStack();
        });

        view.findViewById(R.id.btnSubmitSupportTicket).setOnClickListener(v -> {
            String subject = etSubject.getText().toString().trim();
            String message = etMessage.getText().toString().trim();
            if (subject.isEmpty() || message.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter a topic and message", Toast.LENGTH_SHORT).show();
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
}
