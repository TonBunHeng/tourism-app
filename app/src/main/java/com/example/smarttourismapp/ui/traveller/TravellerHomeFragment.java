package com.example.smarttourismapp.ui.traveller;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.ui.adapters.CategoryAdapter;
import com.example.smarttourismapp.ui.adapters.DestinationAdapter;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.UserUiHelper;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class TravellerHomeFragment extends Fragment {

    private static final String STATE_CATEGORY = "state_home_category";
    private static final String STATE_QUERY = "state_home_query";
    private static final String STATE_GRID_MODE = "state_home_grid_mode";
    private static final String STATE_SORT_OPTION = "state_home_sort_option";
    private static final String STATE_SAVED_ONLY = "state_home_saved_only";
    private static final String STATE_LOCATION = "state_home_location";
    private static final String ALL_CAMBODIA = "All Cambodia";

    private static final int SORT_RECOMMENDED = 0;
    private static final int SORT_RATING = 1;
    private static final int SORT_PRICE_LOW = 2;
    private static final int SORT_PRICE_HIGH = 3;

    private final List<Destination> filteredDestinations = new ArrayList<>();

    private DestinationAdapter destinationAdapter;
    private CategoryAdapter categoryAdapter;
    private TextView tvGreeting;
    private TextView tvLocation;
    private TextView tvPlacesCount;
    private ImageView ivAvatar;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private ImageButton btnFilter;
    private ImageButton btnGridView;
    private ImageButton btnListView;
    private RecyclerView rvDestinations;
    private View layoutEmptyState;
    private View skeletonHome;
    private View contentHome;
    private SwipeRefreshLayout swipeRefresh;

    private String selectedCategoryKey = "All";
    private String searchQuery = "";
    private boolean isGridMode = false;
    private int sortOption = SORT_RECOMMENDED;
    private boolean savedOnly = false;
    private String selectedLocation = ALL_CAMBODIA;
    private long lastSyncRequestMs = 0L;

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

        if (savedInstanceState != null) {
            selectedCategoryKey = savedInstanceState.getString(STATE_CATEGORY, "All");
            searchQuery = savedInstanceState.getString(STATE_QUERY, "");
            isGridMode = savedInstanceState.getBoolean(STATE_GRID_MODE, false);
            sortOption = savedInstanceState.getInt(STATE_SORT_OPTION, SORT_RECOMMENDED);
            savedOnly = savedInstanceState.getBoolean(STATE_SAVED_ONLY, false);
            selectedLocation = savedInstanceState.getString(STATE_LOCATION, ALL_CAMBODIA);
        }

        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvLocation = view.findViewById(R.id.tvLocation);
        tvPlacesCount = view.findViewById(R.id.tvPlacesCount);
        ivAvatar = view.findViewById(R.id.ivAvatar);
        etSearch = view.findViewById(R.id.etSearch);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        btnFilter = view.findViewById(R.id.btnFilter);
        btnGridView = view.findViewById(R.id.btnGridView);
        btnListView = view.findViewById(R.id.btnListView);
        rvDestinations = view.findViewById(R.id.rvDestinations);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        skeletonHome = view.findViewById(R.id.skeletonHome);
        contentHome = view.findViewById(R.id.contentHome);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(() -> {
                swipeRefresh.setRefreshing(false);
                loadRemoteData(true);
            });
        }

        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View cardAvatar = view.findViewById(R.id.cardAvatar);
        View locationRow = view.findViewById(R.id.locationRow);
        View btnViewMapSpots = view.findViewById(R.id.btnViewMapSpots);
        View cardExploreMap = view.findViewById(R.id.cardExploreMap);
        View btnResetEmpty = view.findViewById(R.id.btnResetEmpty);
        RecyclerView rvCategories = view.findViewById(R.id.rvCategories);

        bindUserHeader();
        tvLocation.setText(selectedLocation);

        // Setup Category Chips
        rvCategories.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        categoryAdapter = new CategoryAdapter(
                new ArrayList<>(DestinationRepository.getInstance().getCategoryChips()),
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
                DestinationRepository.getInstance().toggleFavoriteRemote(requireContext(), destination);
                if (destination.isBookmarked()) {
                    ActionMessage.showSuccess(TravellerHomeFragment.this, "Saved " + destination.getTitle());
                } else {
                    ActionMessage.showInfo(TravellerHomeFragment.this, "Removed " + destination.getTitle() + " from saved");
                }
                if (savedOnly && !destination.isBookmarked()) {
                    applyFilters();
                }
            }
        });
        rvDestinations.setAdapter(destinationAdapter);

        updateViewModeToggle(isGridMode);
        btnGridView.setOnClickListener(v -> updateViewModeToggle(true));
        btnListView.setOnClickListener(v -> updateViewModeToggle(false));

        NestedScrollView nestedScrollView = view.findViewById(R.id.nestedScrollView);
        KeyboardUtils.setupFormKeyboardAvoidance(nestedScrollView);

        if (!searchQuery.isEmpty()) {
            etSearch.setText(searchQuery);
            etSearch.setSelection(searchQuery.length());
            btnClearSearch.setVisibility(View.VISIBLE);
        }
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim();
                btnClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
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
        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));

        locationRow.setOnClickListener(v -> showLocationPicker());
        btnNotification.setOnClickListener(v -> openNotifications());
        if (cardAvatar != null) {
            cardAvatar.setOnClickListener(v -> {
                if (getActivity() instanceof TravellerMainActivity) {
                    ((TravellerMainActivity) getActivity()).openProfileTab();
                }
            });
        }
        btnFilter.setOnClickListener(v -> showFilterBottomSheet());
        btnResetEmpty.setOnClickListener(v -> resetAllFilters());

        View.OnClickListener mapClick = v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openExploreTab();
            }
        };
        btnViewMapSpots.setOnClickListener(mapClick);
        cardExploreMap.setOnClickListener(mapClick);

        updateFilterButtonTint();
        SessionManager.getInstance(requireContext())
                .getUserLiveData()
                .observe(getViewLifecycleOwner(), user -> bindUserHeader());
        DestinationRepository.getInstance()
                .getDestinationsLiveData()
                .observe(getViewLifecycleOwner(), destinations -> {
                    if (destinationAdapter != null) {
                        applyFilters();
                    }
                });
        DestinationRepository.getInstance()
                .getCategoriesLiveData()
                .observe(getViewLifecycleOwner(), categories -> {
                    if (categoryAdapter != null && categories != null) {
                        ensureSelectedCategoryValid(categories);
                        categoryAdapter.updateCategories(categories, selectedCategoryKey);
                    }
                });
        DestinationRepository.getInstance()
                .getProvincesLiveData()
                .observe(getViewLifecycleOwner(), provinces -> {
                    if (provinces != null && DestinationRepository.getInstance().hasLoadedProvincesFromNetwork()) {
                        ensureSelectedLocationValid(provinces);
                    }
                });
        SavedRepository.getInstance()
                .getSavedPlacesLiveData()
                .observe(getViewLifecycleOwner(), savedPlaces -> {
                    if (destinationAdapter != null) {
                        applyFilters();
                    }
                });
        if (DestinationRepository.getInstance().hasLoadedPlacesFromNetwork()) {
            applyFilters();
        }
        boolean firstLoad = !DestinationRepository.getInstance().hasLoadedPlacesFromNetwork();
        loadRemoteData(firstLoad);
    }

    @Override
    public void onResume() {
        super.onResume();
        bindUserHeader();
        if (destinationAdapter != null) {
            applyFilters();
            if (System.currentTimeMillis() - lastSyncRequestMs > 2500L) {
                loadRemoteData(false);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CATEGORY, selectedCategoryKey);
        outState.putString(STATE_QUERY, searchQuery);
        outState.putBoolean(STATE_GRID_MODE, isGridMode);
        outState.putInt(STATE_SORT_OPTION, sortOption);
        outState.putBoolean(STATE_SAVED_ONLY, savedOnly);
        outState.putString(STATE_LOCATION, selectedLocation);
    }

    private void bindUserHeader() {
        if (getContext() == null) {
            return;
        }
        if (tvGreeting != null) {
            String displayName = UserUiHelper.getDisplayName(requireContext());
            tvGreeting.setText(
                    getString(R.string.traveller_greeting)
                            .replace("linart", displayName)
                            .replace("Traveller", displayName)
            );
        }
        UserUiHelper.bindAvatar(requireContext(), ivAvatar);
    }

    private void loadRemoteData(boolean showSkeleton) {
        lastSyncRequestMs = System.currentTimeMillis();
        DestinationRepository repo = DestinationRepository.getInstance();
        if (showSkeleton) {
            SkeletonHelper.showSkeleton(skeletonHome, contentHome);
        }
        repo.fetchCategories(true, (categories, fromNetwork) -> {
            if (isAdded() && fromNetwork && categoryAdapter != null) {
                ensureSelectedCategoryValid(categories);
                categoryAdapter.updateCategories(categories, selectedCategoryKey);
            }
        });
        repo.fetchPlaces(true, (destinations, fromNetwork) -> {
            if (!isAdded()) {
                return;
            }
            if (swipeRefresh != null && swipeRefresh.isRefreshing()) {
                swipeRefresh.setRefreshing(false);
            }
            applyFilters();
            SkeletonHelper.hideSkeleton(skeletonHome, contentHome, showSkeleton);
        });
        repo.fetchProvinces(true, null);
        if (SessionManager.getInstance(requireContext()).isLoggedIn()) {
            SavedRepository.getInstance().fetchFavorites(requireContext(), (saved, fromNetwork) -> {
                if (isAdded() && fromNetwork) {
                    applyFilters();
                }
            });
        }
    }

    private void ensureSelectedCategoryValid(@NonNull List<CategoryChip> categories) {
        if ("All".equals(selectedCategoryKey)) {
            return;
        }
        for (CategoryChip chip : categories) {
            if (selectedCategoryKey.equals(chip.getKey())) {
                return;
            }
        }
        selectedCategoryKey = "All";
        applyFilters();
    }

    private void ensureSelectedLocationValid(@NonNull List<ProvinceDto> provinces) {
        if (ALL_CAMBODIA.equals(selectedLocation)) {
            return;
        }
        String cleanProvince = selectedLocation.replace(", Cambodia", "").trim().toLowerCase(Locale.US);
        for (ProvinceDto province : provinces) {
            if (province.getPlacesCount() > 0 && province.getName() != null
                    && province.getName().toLowerCase(Locale.US).equals(cleanProvince)) {
                return;
            }
        }
        selectedLocation = ALL_CAMBODIA;
        if (tvLocation != null) {
            tvLocation.setText(selectedLocation);
        }
        applyFilters();
    }

    private void updateViewModeToggle(boolean gridMode) {
        isGridMode = gridMode;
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
                    || destination.getCategory().equalsIgnoreCase(selectedCategoryKey)
                    || (destination.getRawCategoryName() != null
                    && destination.getRawCategoryName().equalsIgnoreCase(selectedCategoryKey));
            boolean matchesProvince = ALL_CAMBODIA.equals(selectedLocation)
                    || matchesSelectedProvince(destination, selectedLocation);
            boolean matchesSaved = !savedOnly || destination.isBookmarked();
            boolean matchesQuery = queryLower.isEmpty() || matchesSearchQuery(destination, queryLower);

            if (matchesCategory && matchesProvince && matchesSaved && matchesQuery) {
                filteredDestinations.add(destination);
            }
        }

        sortFilteredDestinations();
        destinationAdapter.notifyDataSetChanged();

        int count = filteredDestinations.size();
        tvPlacesCount.setText(count == 1
                ? getString(R.string.traveller_place_count_single)
                : getString(R.string.traveller_places_count_format, count));

        boolean isEmpty = filteredDestinations.isEmpty();
        rvDestinations.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private boolean matchesSelectedProvince(Destination destination, String locationLabel) {
        if (destination.getProvince() == null) {
            return false;
        }
        String cleanProvince = locationLabel.replace(", Cambodia", "").trim().toLowerCase(Locale.US);
        return destination.getProvince().toLowerCase(Locale.US).contains(cleanProvince);
    }

    private boolean matchesSearchQuery(Destination destination, String queryLower) {
        if (destination.getTitle().toLowerCase(Locale.US).contains(queryLower)
                || destination.getProvince().toLowerCase(Locale.US).contains(queryLower)
                || destination.getCategory().toLowerCase(Locale.US).contains(queryLower)
                || (destination.getRawCategoryName() != null
                && destination.getRawCategoryName().toLowerCase(Locale.US).contains(queryLower))
                || destination.getTransportGridLabel().toLowerCase(Locale.US).contains(queryLower)) {
            return true;
        }
        if (destination.getHighlightTag() != null
                && destination.getHighlightTag().toLowerCase(Locale.US).contains(queryLower)) {
            return true;
        }
        if (destination.getTags() != null) {
            for (String tag : destination.getTags()) {
                if (tag.toLowerCase(Locale.US).contains(queryLower)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void sortFilteredDestinations() {
        switch (sortOption) {
            case SORT_RATING:
                filteredDestinations.sort((a, b) -> Double.compare(b.getRating(), a.getRating()));
                break;
            case SORT_PRICE_LOW:
                filteredDestinations.sort(Comparator.comparingInt(Destination::getPricePerDay));
                break;
            case SORT_PRICE_HIGH:
                filteredDestinations.sort((a, b) -> Integer.compare(b.getPricePerDay(), a.getPricePerDay()));
                break;
            case SORT_RECOMMENDED:
            default:
                break;
        }
    }

    private void showFilterBottomSheet() {
        BottomSheetDialog dialog = ModernDialog.createRoundedBottomSheet(requireContext());
        View sheetView = getLayoutInflater().inflate(
                R.layout.dialog_explore_filter,
                (ViewGroup) getView(),
                false
        );
        dialog.setContentView(sheetView);

        RadioGroup rgSortBy = sheetView.findViewById(R.id.rgSortBy);
        MaterialSwitch switchSavedOnly = sheetView.findViewById(R.id.switchSavedOnly);
        View btnFilterReset = sheetView.findViewById(R.id.btnFilterReset);
        View btnApplyFilter = sheetView.findViewById(R.id.btnApplyFilter);

        switch (sortOption) {
            case SORT_RATING:
                rgSortBy.check(R.id.rbSortRating);
                break;
            case SORT_PRICE_LOW:
                rgSortBy.check(R.id.rbSortPriceLow);
                break;
            case SORT_PRICE_HIGH:
                rgSortBy.check(R.id.rbSortPriceHigh);
                break;
            case SORT_RECOMMENDED:
            default:
                rgSortBy.check(R.id.rbSortRecommended);
                break;
        }
        switchSavedOnly.setChecked(savedOnly);

        btnFilterReset.setOnClickListener(v -> {
            rgSortBy.check(R.id.rbSortRecommended);
            switchSavedOnly.setChecked(false);
        });

        btnApplyFilter.setOnClickListener(v -> {
            int checkedId = rgSortBy.getCheckedRadioButtonId();
            if (checkedId == R.id.rbSortRating) {
                sortOption = SORT_RATING;
            } else if (checkedId == R.id.rbSortPriceLow) {
                sortOption = SORT_PRICE_LOW;
            } else if (checkedId == R.id.rbSortPriceHigh) {
                sortOption = SORT_PRICE_HIGH;
            } else {
                sortOption = SORT_RECOMMENDED;
            }
            savedOnly = switchSavedOnly.isChecked();
            updateFilterButtonTint();
            applyFilters();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void updateFilterButtonTint() {
        if (btnFilter == null || getContext() == null) {
            return;
        }
        boolean hasActiveFilter = sortOption != SORT_RECOMMENDED || savedOnly;
        int colorRes = hasActiveFilter ? R.color.app_dialog_accent : R.color.traveller_text_muted;
        btnFilter.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), colorRes)));
    }

    private void showLocationPicker() {
        List<ProvinceDto> provinces = DestinationRepository.getInstance().getProvinces();
        List<String> titlesList = new ArrayList<>();
        List<String> subtitlesList = new ArrayList<>();
        titlesList.add(ALL_CAMBODIA);
        subtitlesList.add("Show all destinations across Cambodia");

        if (!provinces.isEmpty()) {
            for (ProvinceDto province : provinces) {
                if (province.getPlacesCount() > 0 && province.getName() != null) {
                    titlesList.add(province.getName() + ", Cambodia");
                    subtitlesList.add(String.format(
                            Locale.US,
                            "%d places • %.1f★",
                            province.getPlacesCount(),
                            province.getRating() > 0 ? province.getRating() : 4.6
                    ));
                }
            }
        } else if (!DestinationRepository.getInstance().hasLoadedProvincesFromNetwork()) {
            titlesList.add("Siem Reap, Cambodia");
            subtitlesList.add("Angkor Wat, Pub Street & Bayon");
            titlesList.add("Phnom Penh, Cambodia");
            subtitlesList.add("Royal Palace, Riverside & Museums");
            titlesList.add("Preah Sihanouk, Cambodia");
            subtitlesList.add("Koh Rong, Islands & Coastal Beaches");
            titlesList.add("Kampot, Cambodia");
            subtitlesList.add("Bokor Mountain, River & Pepper Farms");
        }

        String[] locations = titlesList.toArray(new String[0]);
        String[] subtitles = subtitlesList.toArray(new String[0]);
        int selectedIndex = 0;
        for (int i = 0; i < locations.length; i++) {
            if (locations[i].equals(selectedLocation)) {
                selectedIndex = i;
                break;
            }
        }
        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                "Select Location",
                "Filter Cambodia destinations by province",
                locations,
                subtitles,
                selectedIndex,
                index -> {
                    selectedLocation = locations[index];
                    tvLocation.setText(selectedLocation);
                    applyFilters();
                }
        );
    }

    private void resetAllFilters() {
        selectedCategoryKey = "All";
        selectedLocation = ALL_CAMBODIA;
        tvLocation.setText(selectedLocation);
        sortOption = SORT_RECOMMENDED;
        savedOnly = false;
        updateFilterButtonTint();
        categoryAdapter.setSelectedKey("All");
        if (etSearch.getText() != null && etSearch.getText().length() > 0) {
            etSearch.setText("");
        } else {
            searchQuery = "";
            applyFilters();
        }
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
}
