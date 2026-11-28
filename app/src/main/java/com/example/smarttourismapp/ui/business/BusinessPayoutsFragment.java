package com.example.smarttourismapp.ui.business;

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

public class BusinessPayoutsFragment extends Fragment {

    private TextView tvPayoutMeta;

    public BusinessPayoutsFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_payouts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvPayoutMeta = view.findViewById(R.id.tvPayoutMeta);
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        view.findViewById(R.id.btnChangePayoutCurrency).setOnClickListener(v -> showCurrencyPicker());
        bindCurrency();
    }

    private void showCurrencyPicker() {
        BusinessRepository repo = BusinessRepository.getInstance();
        String[] currencies = new String[]{"USD ($)", "KHR (៛)"};
        String[] subs = new String[]{
                "United States Dollar — Standard tourist settlement",
                "Cambodian Riel — Local KHQR & domestic payouts"
        };
        int selected = repo.getCurrency(requireContext()).startsWith("USD") ? 0 : 1;
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                "Settlement & Currency",
                "Select default currency for weekly branch payouts.",
                currencies,
                subs,
                selected,
                index -> {
                    repo.setCurrency(requireContext(), currencies[index]);
                    bindCurrency();
                    Toast.makeText(
                            requireContext(),
                            "Settlement currency set to " + currencies[index],
                            Toast.LENGTH_SHORT
                    ).show();
                }
        );
    }

    private void bindCurrency() {
        if (tvPayoutMeta != null && getContext() != null) {
            String currency = BusinessRepository.getInstance().getCurrency(requireContext());
            tvPayoutMeta.setText("Scheduled for Friday, 10:00 AM • " + currency);
        }
    }
}
