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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.BusinessConversation;
import com.example.smarttourismapp.utils.KeyboardUtils;

public class BusinessHomeFragment extends Fragment {

    private boolean isPrioritySaved = false;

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
        View viewNotifDot = view.findViewById(R.id.viewNotifDot);
        EditText etHomeSearch = view.findViewById(R.id.etHomeSearch);
        View cardHeroOperations = view.findViewById(R.id.cardHeroOperations);
        View tvViewAllPriorities = view.findViewById(R.id.tvViewAllPriorities);
        View cardDailyPriority = view.findViewById(R.id.cardDailyPriority);
        ImageButton btnPriorityFavorite = view.findViewById(R.id.btnPriorityFavorite);
        View tvSeeFeed = view.findViewById(R.id.tvSeeFeed);
        View cardRecentActivity = view.findViewById(R.id.cardRecentActivity);

        btnNotification.setOnClickListener(v -> {
            viewNotifDot.setVisibility(View.GONE);
            new AlertDialog.Builder(requireContext())
                    .setTitle("Operations Notifications")
                    .setMessage("• 12 orders are queued for Warehouse A\n• Sophea Kim left feedback (Pub Street Branch)\n• Jamie Lee synced stock levels 2h ago")
                    .setPositiveButton("View Reviews", (d, w) -> {
                        if (getActivity() instanceof BusinessMainActivity) {
                            ((BusinessMainActivity) getActivity()).openReviewTab();
                        }
                    })
                    .setNegativeButton("Close", null)
                    .show();
        });

        etHomeSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = etHomeSearch.getText().toString().trim();
                KeyboardUtils.hideKeyboard(etHomeSearch);
                if (!query.isEmpty()) {
                    Toast.makeText(
                            requireContext(),
                            "Searching operations for \"" + query + "\"",
                            Toast.LENGTH_SHORT
                    ).show();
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
                new AlertDialog.Builder(requireContext())
                        .setTitle("Warehouse A · Daily Priority")
                        .setMessage("12 customer orders are packed and scheduled for 5:00 PM dispatch. 3 staff members are assigned.")
                        .setPositiveButton("OK", null)
                        .show()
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

        tvSeeFeed.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openMessageTab();
            }
        });

        cardRecentActivity.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openChatDetail(
                        new BusinessConversation(
                                "1",
                                "JL",
                                "Jamie Lee (Customer)",
                                "Order #1024: Delivery delayed?",
                                "9:32 AM",
                                2,
                                true,
                                false,
                                false
                        )
                );
            }
        });
    }
}
