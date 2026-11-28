package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;

public class BusinessBranchesFragment extends Fragment {

    public BusinessBranchesFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_branches, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        view.findViewById(R.id.cardBranchPubStreet).setOnClickListener(v -> showBranchDetail(
                "Pub Street Branch",
                "Flagship dining & evening tuk-tuk delivery hub.",
                new String[]{
                        "Manager: Maya Chen (4 staff on duty)",
                        "Hours: 07:00 AM – 11:00 PM",
                        "Rating: 4.8★ across 148 reviews"
                },
                true
        ));

        view.findViewById(R.id.cardBranchOldMarket).setOnClickListener(v -> showBranchDetail(
                "Old Market Branch",
                "Khmer breakfast sets, iced coffee & riverside bookings.",
                new String[]{
                        "Manager: Dara Sok (3 staff on duty)",
                        "Hours: 06:30 AM – 09:30 PM",
                        "Rating: 4.9★ across 112 reviews"
                },
                true
        ));

        view.findViewById(R.id.cardBranchWatBo).setOnClickListener(v -> showBranchDetail(
                "Wat Bo Branch",
                "Sunrise Angkor tour pickups & hotel concierge coordination.",
                new String[]{
                        "Manager: Nary Phan (2 staff on duty)",
                        "Hours: 06:00 AM – 08:00 PM",
                        "Rating: 4.8★ across 82 reviews"
                },
                true
        ));

        view.findViewById(R.id.cardBranchWarehouseA).setOnClickListener(v -> showBranchDetail(
                "Warehouse A",
                "Central packaging & courier fulfillment facility.",
                new String[]{
                        "Lead: Sam Wilson (3 staff assigned)",
                        "Next Dispatch: 5:00 PM Route",
                        "Pending Queue: 12 packed orders"
                },
                false
        ));
    }

    private void showBranchDetail(String name, String summary, String[] details, boolean openReviews) {
        BusinessModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_biz_store,
                getString(R.string.biz_dialog_branch_eyebrow),
                name,
                summary,
                details,
                openReviews ? getString(R.string.common_open_reviews) : getString(R.string.common_open_dashboard),
                () -> {
                    if (getActivity() instanceof BusinessMainActivity) {
                        if (openReviews) {
                            ((BusinessMainActivity) getActivity()).openReviewTab();
                        } else {
                            ((BusinessMainActivity) getActivity()).openDashboardTab();
                        }
                    }
                },
                getString(R.string.common_close),
                false
        );
    }
}
