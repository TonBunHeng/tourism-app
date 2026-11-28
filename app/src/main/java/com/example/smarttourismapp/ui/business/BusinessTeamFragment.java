package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;

public class BusinessTeamFragment extends Fragment {

    public BusinessTeamFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_team, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        view.findViewById(R.id.cardStaffMaya).setOnClickListener(v -> showStaffDetail(
                "Maya Chen",
                "Shift Supervisor • Pub Street Branch",
                new String[]{
                        "Shift: 07:00 AM – 03:30 PM",
                        "Permissions: Order Confirmation & Branch POS",
                        "Contact: +855 12 410 220"
                }
        ));

        view.findViewById(R.id.cardStaffSam).setOnClickListener(v -> showStaffDetail(
                "Sam Wilson",
                "Logistics Lead • Warehouse A",
                new String[]{
                        "Shift: 09:00 AM – 06:00 PM",
                        "Permissions: Dispatch Queue & Inventory Sync",
                        "Contact: +855 12 588 914"
                }
        ));

        view.findViewById(R.id.cardStaffDara).setOnClickListener(v -> showStaffDetail(
                "Dara Sok",
                "Front Desk Lead • Old Market Branch",
                new String[]{
                        "Shift: 06:30 AM – 02:30 PM",
                        "Permissions: Table Reservations & Guest Check-in",
                        "Contact: +855 17 302 885"
                }
        ));

        view.findViewById(R.id.cardStaffNary).setOnClickListener(v -> showStaffDetail(
                "Nary Phan",
                "Tour Coordinator • Wat Bo Branch",
                new String[]{
                        "Shift: 05:00 PM – 09:00 PM",
                        "Permissions: Sunrise Tuk-Tuk & Hotel Transfers",
                        "Contact: +855 89 774 112"
                }
        ));
    }

    private void showStaffDetail(String name, String role, String[] details) {
        BusinessModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_biz_group,
                getString(R.string.biz_dialog_staff_eyebrow),
                name,
                role,
                details,
                getString(R.string.common_close),
                null,
                null,
                false
        );
    }
}
