package com.example.smarttourismapp.ui.business;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.BusinessBranchDto;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.adapters.BusinessBranchAdapter;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.utils.MultipartImageHelper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessBranchesFragment extends Fragment {

    private RecyclerView rvBranches;
    private View layoutEmpty;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvCountBadge;
    private BusinessBranchAdapter adapter;

    private final List<BusinessBranchDto> branches = new ArrayList<>();
    private BusinessBranchDto pendingUploadBranch;
    private Uri pendingCameraUri;

    private ActivityResultLauncher<String> pickGalleryLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;

    public BusinessBranchesFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pickGalleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::handleSelectedImageUri
        );

        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && pendingCameraUri != null) {
                        handleSelectedImageUri(pendingCameraUri);
                    }
                }
        );

        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        launchCameraCapture();
                    } else if (getContext() != null) {
                        Toast.makeText(getContext(), "Camera permission is required to take a photo.", Toast.LENGTH_SHORT).show();
                    }
                }
        );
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

        rvBranches = view.findViewById(R.id.rvBusinessBranches);
        layoutEmpty = view.findViewById(R.id.layoutBranchesEmpty);
        progressBar = view.findViewById(R.id.progressBranches);
        swipeRefresh = view.findViewById(R.id.swipeBranches);
        tvCountBadge = view.findViewById(R.id.tvBranchesCountBadge);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        adapter = new BusinessBranchAdapter(new BusinessBranchAdapter.OnBranchActionListener() {
            @Override
            public void onBranchClicked(BusinessBranchDto branch) {
                showBranchDetail(branch);
            }

            @Override
            public void onUploadPhotoClicked(BusinessBranchDto branch) {
                startImagePickerForBranch(branch);
            }
        });
        rvBranches.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvBranches.setAdapter(adapter);

        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        swipeRefresh.setOnRefreshListener(this::loadBranches);

        final long[] seenBizVersion = {
                RealtimeSyncBus.getInstance().getBusinessVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getBusinessVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getBusinessVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenBizVersion[0]) {
                        seenBizVersion[0] = version;
                        loadBranches();
                    }
                });

        loadBranches();
    }

    private void loadBranches() {
        if (getContext() == null) {
            return;
        }
        if (!swipeRefresh.isRefreshing()) {
            progressBar.setVisibility(View.VISIBLE);
        }
        BusinessRepository repo = BusinessRepository.getInstance();
        repo.fetchBranches(requireContext(), new BusinessRepository.ApiCallback<>() {
            @Override
            public void onSuccess(List<BusinessBranchDto> data, boolean fromRemote) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                branches.clear();
                if (data != null && (!data.isEmpty() || fromRemote)) {
                    branches.addAll(data);
                } else {
                    branches.addAll(repo.getFallbackBranches());
                }
                bindBranches();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                if (branches.isEmpty()) {
                    branches.addAll(repo.getFallbackBranches());
                }
                bindBranches();
            }
        });
    }

    private void bindBranches() {
        adapter.submitList(branches);
        boolean empty = branches.isEmpty();
        rvBranches.setVisibility(empty ? View.GONE : View.VISIBLE);
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (tvCountBadge != null) {
            tvCountBadge.setText(String.format(Locale.US, "%d %s", branches.size(),
                    branches.size() == 1 ? "Branch" : "Branches"));
        }
    }

    private void showBranchDetail(BusinessBranchDto branch) {
        List<String> details = new ArrayList<>();
        if (branch.getManagerName() != null && !branch.getManagerName().isEmpty()) {
            String staffInfo = branch.getStaffCount() > 0
                    ? " (" + branch.getStaffCount() + " staff)"
                    : "";
            details.add((branch.isWarehouse() ? "Lead: " : "Manager: ") + branch.getManagerName() + staffInfo);
        }
        if (branch.getAddress() != null && !branch.getAddress().isEmpty()) {
            details.add("Address: " + branch.getAddress());
        }
        if (branch.getOperatingHours() != null && !branch.getOperatingHours().isEmpty()) {
            details.add("Hours: " + branch.getOperatingHours());
        }
        if (branch.getPhone() != null && !branch.getPhone().isEmpty()) {
            details.add("Phone: " + branch.getPhone());
        }
        if (branch.getRating() > 0) {
            details.add(String.format(Locale.US, "Rating: %.1f★ across %d reviews",
                    branch.getRating(), branch.getReviewCount()));
        } else if (branch.getPendingQueueCount() > 0) {
            details.add("Pending Queue: " + branch.getPendingQueueCount() + " packed orders");
        }

        boolean openReviews = !branch.isWarehouse();
        BusinessModernDialog.showInfoDialog(
                requireContext(),
                branch.isWarehouse() ? R.drawable.ic_biz_layers : R.drawable.ic_biz_store,
                getString(R.string.biz_dialog_branch_eyebrow),
                branch.getName() != null ? branch.getName() : "Branch",
                branch.getDescription() != null && !branch.getDescription().isEmpty()
                        ? branch.getDescription()
                        : "Business location connected to your owner workspace.",
                details.toArray(new String[0]),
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

    private void startImagePickerForBranch(BusinessBranchDto branch) {
        pendingUploadBranch = branch;
        String[] options = new String[]{"Take Photo with Camera", "Choose from Gallery"};
        String[] subs = new String[]{
                "Capture a new photo of " + (branch.getName() != null ? branch.getName() : "this location"),
                "Select an existing photo from your device"
        };
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                "Upload Location Photo",
                "Update cover photo via Multipart Upload",
                options,
                subs,
                1,
                index -> {
                    if (index == 0) {
                        ensureCameraAndLaunch();
                    } else {
                        pickGalleryLauncher.launch("image/*");
                    }
                }
        );
    }

    private void ensureCameraAndLaunch() {
        if (getContext() == null) {
            return;
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCameraCapture() {
        if (getContext() == null) {
            return;
        }
        try {
            pendingCameraUri = MultipartImageHelper.createCameraImageUri(requireContext(), "branch_photo");
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Toast.makeText(requireContext(), "Unable to open camera", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleSelectedImageUri(@Nullable Uri uri) {
        if (uri == null || getContext() == null || pendingUploadBranch == null) {
            return;
        }
        BusinessBranchDto targetBranch = pendingUploadBranch;
        progressBar.setVisibility(View.VISIBLE);
        MultipartImageHelper.prepareCompressedImageFileAsync(
                requireContext(),
                uri,
                "branch_" + targetBranch.getId() + ".jpg",
                false,
                compressed -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    if (compressed == null) {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Could not prepare selected image", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    uploadBranchImage(targetBranch, compressed);
                }
        );
    }

    private void uploadBranchImage(@NonNull BusinessBranchDto targetBranch, @NonNull File compressed) {
        BusinessRepository.getInstance().uploadBranchImage(
                requireContext(),
                targetBranch.getId(),
                compressed,
                new BusinessRepository.ApiCallback<>() {
                    @Override
                    public void onSuccess(BusinessBranchDto updated, boolean fromRemote) {
                        if (!isAdded()) {
                            return;
                        }
                        progressBar.setVisibility(View.GONE);
                        if (updated != null && updated.getCoverImageUrl() != null) {
                            targetBranch.setCoverImageUrl(updated.getCoverImageUrl());
                        } else {
                            targetBranch.setCoverImageUrl(compressed.getAbsolutePath());
                        }
                        bindBranches();
                        Toast.makeText(requireContext(), "Location photo uploaded", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) {
                            return;
                        }
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }
}
