package com.example.smarttourismapp.ui.traveller;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.ui.adapters.CategoryAdapter;
import com.example.smarttourismapp.ui.adapters.DestinationAdapter;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.KeyboardUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TravellerHomeFragment extends Fragment {

    private final List<Destination> filteredDestinations = new ArrayList<>();

    private DestinationAdapter destinationAdapter;
    private TextView tvPlacesCount;
    private ImageButton btnGridView;
    private ImageButton btnListView;

    private String selectedCategoryKey = "All";
    private String searchQuery = "";

    public TravellerHomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_traveller_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvPlacesCount = view.findViewById(R.id.tvPlacesCount);
        btnGridView = view.findViewById(R.id.btnGridView);
        btnListView = view.findViewById(R.id.btnListView);
        EditText etSearch = view.findViewById(R.id.etSearch);
        ImageButton btnFilter = view.findViewById(R.id.btnFilter);
        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View cardAvatar = view.findViewById(R.id.cardAvatar);
        View locationRow = view.findViewById(R.id.locationRow);
        View btnViewMapSpots = view.findViewById(R.id.btnViewMapSpots);
        View cardExploreMap = view.findViewById(R.id.cardExploreMap);
        RecyclerView rvCategories = view.findViewById(R.id.rvCategories);
        RecyclerView rvDestinations = view.findViewById(R.id.rvDestinations);

        // Setup Category Chips
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        CategoryAdapter categoryAdapter = new CategoryAdapter(
                DestinationRepository.getInstance().getCategoryChips(),
                selectedCategoryKey,
                category -> {
                    selectedCategoryKey = category.getKey();
                    applyFilters();
                }
        );
        rvCategories.setAdapter(categoryAdapter);

        // Listen for bookmark updates from TravellerDestinationDetailFragment
        getParentFragmentManager().setFragmentResultListener(
                TravellerDestinationDetailFragment.RESULT_BOOKMARK_KEY,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    if (destinationAdapter != null) {
                        applyFilters();
                    }
                }
        );

        // Setup Destinations List / Grid
        rvDestinations.setLayoutManager(new LinearLayoutManager(requireContext()));
        destinationAdapter = new DestinationAdapter(filteredDestinations, new DestinationAdapter.OnDestinationActionListener() {
            @Override
            public void onDestinationClicked(Destination destination) {
                openDestinationDetail(destination);
            }

            @Override
            public void onBookmarkToggled(Destination destination, int position) {
                String msg = destination.isBookmarked()
                        ? "Saved " + destination.getTitle()
                        : "Removed " + destination.getTitle() + " from saved";
                showToast(msg);
            }
        });
        rvDestinations.setAdapter(destinationAdapter);

        // Default to List mode and allow toggling to Grid mode
        updateViewModeToggle(false);
        btnGridView.setOnClickListener(v -> updateViewModeToggle(true));
        btnListView.setOnClickListener(v -> updateViewModeToggle(false));

        NestedScrollView nestedScrollView = view.findViewById(R.id.nestedScrollView);
        KeyboardUtils.setupFormKeyboardAvoidance(nestedScrollView);

        // Search input filtering
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                etSearch.clearFocus();
                KeyboardUtils.hideKeyboard(etSearch);
                return true;
            }
            return false;
        });

        // Header & Map interactions
        locationRow.setOnClickListener(v -> showToast("Current location: Siem Reap, Cambodia"));
        btnNotification.setOnClickListener(v -> openNotifications());
        if (cardAvatar != null) {
            cardAvatar.setOnClickListener(v -> {
                if (getActivity() instanceof TravellerMainActivity) {
                    ((TravellerMainActivity) getActivity()).openProfileTab();
                }
            });
        }
        btnFilter.setOnClickListener(v -> showToast("Filter options"));
        View.OnClickListener mapClick = v -> showToast("Opening 34 spots on interactive map");
        btnViewMapSpots.setOnClickListener(mapClick);
        cardExploreMap.setOnClickListener(mapClick);

        applyFilters();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (destinationAdapter != null) {
            applyFilters();
        }
    }

    private void updateViewModeToggle(boolean gridMode) {
        destinationAdapter.setGridMode(gridMode);
        if (gridMode) {
            btnGridView.setBackgroundResource(R.drawable.bg_view_toggle_active);
            btnListView.setBackground(null);
            btnGridView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_dark));
            btnListView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_hint));
        } else {
            btnListView.setBackgroundResource(R.drawable.bg_view_toggle_active);
            btnGridView.setBackground(null);
            btnListView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_dark));
            btnGridView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_hint));
        }
    }

    private void applyFilters() {
        filteredDestinations.clear();
        String queryLower = searchQuery.toLowerCase(Locale.US);

        for (Destination destination : DestinationRepository.getInstance().getDestinations()) {
            boolean matchesCategory = "All".equals(selectedCategoryKey)
                    || destination.getCategory().equalsIgnoreCase(selectedCategoryKey);
            boolean matchesQuery = queryLower.isEmpty()
                    || destination.getTitle().toLowerCase(Locale.US).contains(queryLower)
                    || destination.getProvince().toLowerCase(Locale.US).contains(queryLower)
                    || destination.getCategory().toLowerCase(Locale.US).contains(queryLower);

            if (matchesCategory && matchesQuery) {
                filteredDestinations.add(destination);
            }
        }

        destinationAdapter.notifyDataSetChanged();
        tvPlacesCount.setText(getString(R.string.traveller_places_count_format, filteredDestinations.size()));
    }

    private void openNotifications() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.navHostFragment, NotificationsFragment.newInstance(), "NOTIFICATIONS")
                .addToBackStack("NOTIFICATIONS")
                .commit();
    }

    private void openDestinationDetail(Destination destination) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.navHostFragment, TravellerDestinationDetailFragment.newInstance(destination), "DETAIL")
                .addToBackStack("DETAIL")
                .commit();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
