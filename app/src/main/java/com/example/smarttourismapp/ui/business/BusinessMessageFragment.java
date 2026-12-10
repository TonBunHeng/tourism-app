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
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.BusinessConversation;
import com.example.smarttourismapp.ui.adapters.BusinessInboxAdapter;
import com.example.smarttourismapp.ui.common.message.ActionMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessMessageFragment extends Fragment {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_UNREAD = 1;
    private static final int FILTER_STAFF = 2;

    private final List<BusinessConversation> allConversations = new ArrayList<>();
    private BusinessInboxAdapter adapter;

    private TextView chipFilterAll;
    private TextView chipFilterUnread;
    private TextView chipFilterStaff;

    private int activeFilter = FILTER_ALL;
    private String searchQuery = "";

    public BusinessMessageFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_message, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnComposeMessage = view.findViewById(R.id.btnComposeMessage);
        EditText etInboxSearch = view.findViewById(R.id.etInboxSearch);
        chipFilterAll = view.findViewById(R.id.chipFilterAll);
        chipFilterUnread = view.findViewById(R.id.chipFilterUnread);
        chipFilterStaff = view.findViewById(R.id.chipFilterStaff);
        RecyclerView rvInbox = view.findViewById(R.id.rvInbox);

        seedConversations();

        adapter = new BusinessInboxAdapter(conversation -> {
            // openChatDetail disabled
        });

        rvInbox.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvInbox.setAdapter(adapter);

        chipFilterAll.setOnClickListener(v -> selectFilter(FILTER_ALL));
        chipFilterUnread.setOnClickListener(v -> selectFilter(FILTER_UNREAD));
        chipFilterStaff.setOnClickListener(v -> selectFilter(FILTER_STAFF));

        btnComposeMessage.setOnClickListener(v ->
                ActionMessage.showInfo(this, getString(R.string.biz_message_new))
        );

        etInboxSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        applyFilters();
    }

    private void seedConversations() {
        allConversations.clear();
        allConversations.add(new BusinessConversation(
                "1", "JL", "Jamie Lee (Customer)",
                "Order #1024: Delivery delayed?", "9:32 AM", 2, true, false, false
        ));
        allConversations.add(new BusinessConversation(
                "2", "DS", "Design studio (Supplier)",
                "Invoice for Q3 marketing assets", "9:15 AM", 5, false, false, true
        ));
        allConversations.add(new BusinessConversation(
                "3", "MC", "Maya Chen (Staff)",
                "Shift coverage for Friday", "8:48 AM", 1, true, true, false
        ));
        allConversations.add(new BusinessConversation(
                "4", "SW", "Sam Wilson (Staff)",
                "You: Friday shift confirmed. Thank you!", "Yesterday", 0, false, true, false
        ));
        allConversations.add(new BusinessConversation(
                "5", "CS", "Commons Supply",
                "Your restock is ready for dispatch", "Yesterday", 0, false, false, true
        ));
        allConversations.add(new BusinessConversation(
                "6", "NP", "Nina Patel (Customer)",
                "Can I update my order details?", "Tuesday", 0, false, false, false
        ));
    }

    private void selectFilter(int filter) {
        activeFilter = filter;
        updateFilterChipStyle(chipFilterAll, filter == FILTER_ALL);
        updateFilterChipStyle(chipFilterUnread, filter == FILTER_UNREAD);
        updateFilterChipStyle(chipFilterStaff, filter == FILTER_STAFF);
        applyFilters();
    }

    private void updateFilterChipStyle(TextView chip, boolean selected) {
        chip.setBackgroundResource(
                selected ? R.drawable.bg_biz_chip_selected : R.drawable.bg_biz_chip_unselected
        );
        chip.setTextColor(selected
                ? 0xFFFFFFFF
                : ContextCompat.getColor(requireContext(), R.color.traveller_text_muted));
    }

    private void applyFilters() {
        List<BusinessConversation> filtered = new ArrayList<>();
        for (BusinessConversation c : allConversations) {
            if (activeFilter == FILTER_UNREAD && c.getUnreadCount() <= 0) {
                continue;
            }
            if (activeFilter == FILTER_STAFF && !c.isStaff()) {
                continue;
            }
            if (!searchQuery.isEmpty()) {
                boolean matchesName = c.getSenderName().toLowerCase(Locale.ROOT).contains(searchQuery);
                boolean matchesPreview = c.getLastMessage().toLowerCase(Locale.ROOT).contains(searchQuery);
                if (!matchesName && !matchesPreview) {
                    continue;
                }
            }
            filtered.add(c);
        }
        adapter.submitList(filtered);
    }
}
