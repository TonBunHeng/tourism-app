package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.response.SupportTicketDto;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.adapters.BusinessSupportTicketAdapter;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class BusinessSupportFragment extends Fragment {

    private EditText etSubject;
    private EditText etMessage;
    private MaterialButton btnSubmit;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvTickets;
    private TextView tvNoTickets;
    private BusinessSupportTicketAdapter ticketAdapter;
    private final List<SupportTicketDto> tickets = new ArrayList<>();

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

        etSubject = view.findViewById(R.id.etSupportSubject);
        etMessage = view.findViewById(R.id.etSupportMessage);
        btnSubmit = view.findViewById(R.id.btnSubmitSupportTicket);
        progressBar = view.findViewById(R.id.progressSupport);
        swipeRefresh = view.findViewById(R.id.swipeSupport);
        rvTickets = view.findViewById(R.id.rvSupportTickets);
        tvNoTickets = view.findViewById(R.id.tvNoTickets);

        KeyboardUtils.attachFocusHighlight(etSubject, etSubject);
        KeyboardUtils.attachFocusHighlight(etMessage, etMessage);
        attachClearActivatedWatcher(etSubject);
        attachClearActivatedWatcher(etMessage);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etSubject);
            requireActivity().getSupportFragmentManager().popBackStack();
        });

        ticketAdapter = new BusinessSupportTicketAdapter(this::showTicketDetail);
        rvTickets.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTickets.setAdapter(ticketAdapter);

        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        swipeRefresh.setOnRefreshListener(this::loadTickets);

        btnSubmit.setOnClickListener(v -> submitTicket());

        loadTickets();
    }

    private void loadTickets() {
        if (getContext() == null) {
            return;
        }
        if (!swipeRefresh.isRefreshing()) {
            progressBar.setVisibility(View.VISIBLE);
        }
        BusinessRepository repo = BusinessRepository.getInstance();
        repo.fetchSupportTickets(requireContext(), new BusinessRepository.ApiCallback<>() {
            @Override
            public void onSuccess(List<SupportTicketDto> data, boolean fromRemote) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                tickets.clear();
                if (data != null) {
                    tickets.addAll(data);
                }
                bindTickets();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                tickets.clear();
                tickets.addAll(repo.getCachedTickets());
                bindTickets();
            }
        });
    }

    private void submitTicket() {
        String subject = etSubject.getText().toString().trim();
        String message = etMessage.getText().toString().trim();
        if (subject.isEmpty() || message.isEmpty()) {
            Toast.makeText(requireContext(), R.string.biz_support_fields_required, Toast.LENGTH_SHORT).show();
            return;
        }

        KeyboardUtils.hideKeyboard(etSubject);
        btnSubmit.setEnabled(false);
        btnSubmit.setText(R.string.biz_support_submitting);
        progressBar.setVisibility(View.VISIBLE);

        BusinessRepository.getInstance().submitSupportTicket(
                requireContext(),
                subject,
                message,
                "Business Support",
                new BusinessRepository.ApiCallback<>() {
                    @Override
                    public void onSuccess(SupportTicketDto created, boolean fromRemote) {
                        if (!isAdded()) {
                            return;
                        }
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText(R.string.biz_support_submit);
                        progressBar.setVisibility(View.GONE);
                        etSubject.setText("");
                        etMessage.setText("");

                        if (created != null) {
                            tickets.add(0, created);
                            bindTickets();
                        }

                        String ticketLabel = created != null ? created.getTicketCode() : "TKT-NEW";
                        String slaLabel = created != null ? created.getResponseSla() : getString(R.string.biz_support_sla_default);

                        BusinessModernDialog.showInfoDialog(
                                requireContext(),
                                R.drawable.ic_biz_check_circle,
                                getString(R.string.biz_dialog_ticket_title),
                                getString(R.string.biz_dialog_ticket_subtitle),
                                getString(R.string.biz_dialog_ticket_msg),
                                new String[]{
                                        getString(R.string.biz_support_ticket_id, ticketLabel),
                                        getString(R.string.biz_support_topic, subject),
                                        getString(R.string.biz_detail_response_sla, slaLabel)
                                },
                                getString(R.string.common_done),
                                null,
                                null,
                                false
                        );
                    }

                    @Override
                    public void onError(String errorMessage) {
                        if (!isAdded()) {
                            return;
                        }
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText(R.string.biz_support_submit);
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void bindTickets() {
        ticketAdapter.submitList(tickets);
        boolean empty = tickets.isEmpty();
        rvTickets.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvNoTickets.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void showTicketDetail(SupportTicketDto ticket) {
        BusinessModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_biz_check_circle,
                getString(R.string.biz_support_ticket_eyebrow, ticket.getTicketCode()),
                ticket.getSubject() != null
                        ? ticket.getSubject()
                        : getString(R.string.biz_support_ticket_fallback),
                ticket.getMessage() != null ? ticket.getMessage() : "",
                new String[]{
                        getString(R.string.biz_detail_status, ticket.getStatus()),
                        getString(R.string.biz_detail_response_sla, ticket.getResponseSla())
                },
                getString(R.string.common_close),
                null,
                null,
                false
        );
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
