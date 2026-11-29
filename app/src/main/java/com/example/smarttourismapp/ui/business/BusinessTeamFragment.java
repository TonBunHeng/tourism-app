package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.BusinessTeamDto;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.adapters.BusinessTeamAdapter;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;

import java.util.ArrayList;
import java.util.List;

public class BusinessTeamFragment extends Fragment {

    private TextView tvTotalStaffVal;
    private TextView tvOnShiftVal;
    private TextView tvLocationsVal;
    private TextView tvTeamEmpty;
    private RecyclerView rvTeamStaff;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private BusinessTeamAdapter teamAdapter;

    private BusinessTeamDto currentTeam;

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

        tvTotalStaffVal = view.findViewById(R.id.tvTotalStaffVal);
        tvOnShiftVal = view.findViewById(R.id.tvOnShiftVal);
        tvLocationsVal = view.findViewById(R.id.tvLocationsVal);
        tvTeamEmpty = view.findViewById(R.id.tvTeamEmpty);
        rvTeamStaff = view.findViewById(R.id.rvTeamStaff);
        progressBar = view.findViewById(R.id.progressTeam);
        swipeRefresh = view.findViewById(R.id.swipeTeam);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        teamAdapter = new BusinessTeamAdapter(this::showStaffDetail);
        rvTeamStaff.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTeamStaff.setAdapter(teamAdapter);

        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        swipeRefresh.setOnRefreshListener(this::loadTeam);

        final long[] seenBizVersion = {
                RealtimeSyncBus.getInstance().getBusinessVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getBusinessVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getBusinessVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenBizVersion[0]) {
                        seenBizVersion[0] = version;
                        loadTeam();
                    }
                });

        currentTeam = BusinessRepository.getInstance().getFallbackTeam();
        bindTeam();
        loadTeam();
    }

    private void loadTeam() {
        if (getContext() == null) {
            return;
        }
        if (!swipeRefresh.isRefreshing()) {
            progressBar.setVisibility(View.VISIBLE);
        }
        BusinessRepository repo = BusinessRepository.getInstance();
        repo.fetchTeam(requireContext(), new BusinessRepository.ApiCallback<>() {
            @Override
            public void onSuccess(BusinessTeamDto data, boolean fromRemote) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                if (data != null) {
                    currentTeam = data;
                    bindTeam();
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                if (currentTeam == null) {
                    currentTeam = repo.getFallbackTeam();
                }
                bindTeam();
            }
        });
    }

    private void bindTeam() {
        if (currentTeam == null) {
            return;
        }
        tvTotalStaffVal.setText(String.valueOf(currentTeam.getTotalStaff()));
        tvOnShiftVal.setText(String.valueOf(currentTeam.getOnShiftCount()));
        tvLocationsVal.setText(String.valueOf(currentTeam.getLocationsCount()));

        List<BusinessTeamDto.StaffMemberDto> staff = currentTeam.getStaff();
        teamAdapter.submitList(staff);
        boolean empty = staff == null || staff.isEmpty();
        rvTeamStaff.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvTeamEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void showStaffDetail(BusinessTeamDto.StaffMemberDto member) {
        List<String> details = new ArrayList<>();
        if (member.getShiftTime() != null && !member.getShiftTime().isEmpty()) {
            details.add("Shift: " + member.getShiftTime());
        }
        if (member.getPermissions() != null && !member.getPermissions().isEmpty()) {
            details.add("Permissions: " + member.getPermissions());
        }
        if (member.getPhone() != null && !member.getPhone().isEmpty()) {
            details.add("Contact: " + member.getPhone());
        }
        if (member.getEmail() != null && !member.getEmail().isEmpty()) {
            details.add("Email: " + member.getEmail());
        }

        String roleLine = (member.getRole() != null ? member.getRole() : "Staff")
                + " • "
                + (member.getBranchName() != null ? member.getBranchName() : "Main Branch");

        BusinessModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_biz_group,
                getString(R.string.biz_dialog_staff_eyebrow),
                member.getName() != null ? member.getName() : "Staff Member",
                roleLine,
                details.toArray(new String[0]),
                getString(R.string.common_close),
                null,
                null,
                false
        );
    }
}
