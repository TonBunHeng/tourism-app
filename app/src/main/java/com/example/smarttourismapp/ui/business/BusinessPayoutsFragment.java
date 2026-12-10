package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.BusinessPayoutsDto;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.adapters.BusinessSettlementAdapter;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;

import java.util.List;
import java.util.Locale;

public class BusinessPayoutsFragment extends Fragment {

    private TextView tvNextPayoutAmount;
    private TextView tvPayoutMeta;
    private TextView tvAccountName;
    private TextView tvAccountMethods;
    private TextView tvAccountVerified;
    private TextView tvNoSettlements;
    private RecyclerView rvRecentSettlements;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private BusinessSettlementAdapter settlementAdapter;

    private BusinessPayoutsDto currentPayouts;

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

        tvNextPayoutAmount = view.findViewById(R.id.tvNextPayoutAmount);
        tvPayoutMeta = view.findViewById(R.id.tvPayoutMeta);
        tvAccountName = view.findViewById(R.id.tvAccountName);
        tvAccountMethods = view.findViewById(R.id.tvAccountMethods);
        tvAccountVerified = view.findViewById(R.id.tvAccountVerified);
        tvNoSettlements = view.findViewById(R.id.tvNoSettlements);
        rvRecentSettlements = view.findViewById(R.id.rvRecentSettlements);
        progressBar = view.findViewById(R.id.progressPayouts);
        swipeRefresh = view.findViewById(R.id.swipePayouts);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );
        view.findViewById(R.id.btnChangePayoutCurrency).setOnClickListener(v -> showCurrencyPicker());

        settlementAdapter = new BusinessSettlementAdapter(this::showSettlementDetail);
        rvRecentSettlements.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRecentSettlements.setAdapter(settlementAdapter);

        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        swipeRefresh.setOnRefreshListener(this::loadPayouts);

        final long[] seenBizVersion = {
                RealtimeSyncBus.getInstance().getBusinessVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getBusinessVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getBusinessVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenBizVersion[0]) {
                        seenBizVersion[0] = version;
                        loadPayouts();
                    }
                });

        currentPayouts = BusinessRepository.getInstance().getFallbackPayouts(requireContext());
        bindPayouts();
        loadPayouts();
    }

    private void loadPayouts() {
        if (getContext() == null) {
            return;
        }
        if (!swipeRefresh.isRefreshing()) {
            progressBar.setVisibility(View.VISIBLE);
        }
        BusinessRepository repo = BusinessRepository.getInstance();
        repo.fetchPayouts(requireContext(), new BusinessRepository.ApiCallback<>() {
            @Override
            public void onSuccess(BusinessPayoutsDto data, boolean fromRemote) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                if (data != null) {
                    currentPayouts = data;
                    bindPayouts();
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                if (currentPayouts == null) {
                    currentPayouts = repo.getFallbackPayouts(requireContext());
                }
                bindPayouts();
            }
        });
    }

    private void showCurrencyPicker() {
        BusinessRepository repo = BusinessRepository.getInstance();
        String[] currencies = new String[]{"USD ($)", "KHR (៛)"};
        String[] subs = getResources().getStringArray(R.array.biz_currency_subs);
        int selected = repo.getCurrency(requireContext()).toUpperCase(Locale.US).contains("USD") ? 0 : 1;
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.biz_payouts_currency_title),
                getString(R.string.biz_payouts_currency_sub),
                currencies,
                subs,
                selected,
                index -> {
                    String chosen = currencies[index];
                    progressBar.setVisibility(View.VISIBLE);
                    repo.updatePayoutCurrency(requireContext(), chosen, new BusinessRepository.ApiCallback<>() {
                        @Override
                        public void onSuccess(BusinessPayoutsDto data, boolean fromRemote) {
                            if (!isAdded()) {
                                return;
                            }
                            progressBar.setVisibility(View.GONE);
                            if (data != null) {
                                currentPayouts = data;
                            } else if (currentPayouts != null) {
                                currentPayouts.setCurrency(chosen);
                            }
                            bindPayouts();
                            Toast.makeText(
                                    requireContext(),
                                    getString(R.string.biz_payouts_currency_set, chosen),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) {
                                return;
                            }
                            progressBar.setVisibility(View.GONE);
                            if (currentPayouts != null) {
                                currentPayouts.setCurrency(chosen);
                            }
                            bindPayouts();
                            Toast.makeText(
                                    requireContext(),
                                    getString(R.string.biz_payouts_currency_set, chosen),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    });
                }
        );
    }

    private void bindPayouts() {
        if (getContext() == null || currentPayouts == null) {
            return;
        }
        String currency = BusinessRepository.getInstance().getCurrency(requireContext());
        if (currentPayouts.getCurrency() != null && !currentPayouts.getCurrency().isEmpty()) {
            currency = currentPayouts.getCurrency();
        }
        boolean isKhr = currency.toUpperCase(Locale.US).contains("KHR");
        if (isKhr) {
            long khrAmount = Math.round(currentPayouts.getNextPayoutAmount() * 4100.0);
            tvNextPayoutAmount.setText(String.format(Locale.US, "%,d ៛", khrAmount));
        } else {
            tvNextPayoutAmount.setText(String.format(Locale.US, "$%,.2f", currentPayouts.getNextPayoutAmount()));
        }

        String schedule = currentPayouts.getNextPayoutDate() != null && !currentPayouts.getNextPayoutDate().isEmpty()
                ? currentPayouts.getNextPayoutDate()
                : getString(R.string.biz_payouts_schedule_default);
        tvPayoutMeta.setText(getString(R.string.fmt_bullet_pair, schedule, currency));

        BusinessPayoutsDto.SettlementAccountDto account = currentPayouts.getSettlementAccount();
        if (account != null) {
            tvAccountName.setText(account.getBankName() != null ? account.getBankName() : "ABA Business");
            tvAccountMethods.setText(account.getPaymentMethods() != null ? account.getPaymentMethods() : "KHQR, Visa & Mastercard");
            tvAccountVerified.setText(account.isVerified() ? R.string.biz_status_verified : R.string.biz_status_pending);
        } else {
            tvAccountName.setText(R.string.biz_payouts_demo_account);
            tvAccountMethods.setText(R.string.biz_payouts_methods_enabled);
            tvAccountVerified.setText(R.string.biz_status_verified);
        }

        List<BusinessPayoutsDto.SettlementItemDto> settlements = currentPayouts.getRecentSettlements();
        settlementAdapter.submitList(settlements, currency);
        boolean empty = settlements == null || settlements.isEmpty();
        rvRecentSettlements.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvNoSettlements.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void showSettlementDetail(BusinessPayoutsDto.SettlementItemDto settlement) {
        String amountText = String.format(Locale.US, "+$%,.2f", settlement.getAmount());
        BusinessModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_biz_wallet,
                getString(R.string.biz_payouts_receipt_eyebrow),
                settlement.getTitle() != null
                        ? settlement.getTitle()
                        : getString(R.string.biz_payouts_settlement_fallback),
                settlement.getAccountLabel() != null
                        ? settlement.getAccountLabel()
                        : getString(R.string.biz_payouts_account_fallback),
                new String[]{
                        getString(R.string.biz_detail_date, settlement.getSettledAt() != null
                                ? settlement.getSettledAt()
                                : getString(R.string.biz_recent)),
                        getString(R.string.biz_detail_amount, amountText),
                        getString(R.string.biz_detail_status, settlement.getStatus() != null
                                ? settlement.getStatus()
                                : getString(R.string.biz_payouts_status_settled))
                },
                getString(R.string.common_done),
                null,
                null,
                false
        );
    }
}
