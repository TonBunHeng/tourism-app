package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.utils.KeyboardUtils;

public class BusinessHomeFragment extends Fragment {

    private boolean isPrioritySaved = false;
    private View viewNotifDot;

    public BusinessHomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnNotification = view.findViewById(R.id.btnNotification);
        viewNotifDot = view.findViewById(R.id.viewNotifDot);
        EditText etHomeSearch = view.findViewById(R.id.etHomeSearch);
        View cardHeroOperations = view.findViewById(R.id.cardHeroOperations);
        View tvViewAllPriorities = view.findViewById(R.id.tvViewAllPriorities);
        View cardDailyPriority = view.findViewById(R.id.cardDailyPriority);
        ImageButton btnPriorityFavorite = view.findViewById(R.id.btnPriorityFavorite);

        updateNotifDot();

        btnNotification.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openNotificationsScreen();
            }
        });

        etHomeSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = etHomeSearch.getText().toString().trim();
                KeyboardUtils.hideKeyboard(etHomeSearch);
                if (!query.isEmpty()) {
                    BusinessModernDialog.showInfoDialog(
                            requireContext(),
                            R.drawable.ic_search,
                            "QUICK SEARCH",
                            "Search: \"" + query + "\"",
                            "Matched items across your Siem Reap operations:",
                            new String[]{
                                    "• Warehouse A: 12 orders queued for 5:00 PM dispatch",
                                    "• Pub Street Branch: 1 new review needing reply",
                                    "• Staff Roster: Maya Chen & Sam Wilson on duty"
                            },
                            "Open Dashboard",
                            () -> {
                                if (getActivity() instanceof BusinessMainActivity) {
                                    ((BusinessMainActivity) getActivity()).openDashboardTab();
                                }
                            },
                            "Close",
                            false
                    );
                }
                return true;
            }
            return false;
        });

        cardHeroOperations.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openDashboardTab();
            }
        });

        tvViewAllPriorities.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openDashboardTab();
            }
        });

        cardDailyPriority.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_layers,
                        "OPERATIONS • TODAY",
                        "Warehouse A · Daily Priority",
                        "12 customer orders are packed and scheduled for 5:00 PM dispatch.",
                        new String[]{
                                "• Assigned Staff: 3 team members on packing line",
                                "• Pickup Window: 4:45 PM – 5:15 PM",
                                "• Route Coverage: Wat Bo, Old Market & Pub Street"
                        },
                        "View Dashboard",
                        () -> {
                            if (getActivity() instanceof BusinessMainActivity) {
                                ((BusinessMainActivity) getActivity()).openDashboardTab();
                            }
                        },
                        "Close",
                        false
                )
        );

        btnPriorityFavorite.setOnClickListener(v -> {
            isPrioritySaved = !isPrioritySaved;
            btnPriorityFavorite.setImageResource(
                    isPrioritySaved
                            ? R.drawable.ic_saved_heart_filled
                            : R.drawable.ic_saved_heart_outline
            );
            Toast.makeText(
                    requireContext(),
                    isPrioritySaved ? "Pinned to daily priorities" : "Removed from pinned priorities",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        updateNotifDot();
    }

    private void updateNotifDot() {
        if (viewNotifDot != null) {
            int unread = BusinessRepository.getInstance().getUnreadNotificationCount();
            viewNotifDot.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
        }
    }
}
