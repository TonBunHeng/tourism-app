package com.example.smarttourismapp.ui.traveller;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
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
import com.example.smarttourismapp.data.remote.NetworkStatusMonitor;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.ui.adapters.CategoryAdapter;
import com.example.smarttourismapp.ui.adapters.DestinationAdapter;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.common.network.FeedStatusUiHelper;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.UserUiHelper;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class TravellerExploreFragment extends Fragment {

    private static final String STATE_CATEGORY = "state_category";
    private static final String STATE_QUERY = "state_query";
    private static final String STATE_GRID_MODE = "state_grid_mode";
    private static final String STATE_SORT_OPTION = "state_sort_option";
    private static final String STATE_SAVED_ONLY = "state_saved_only";
    private static final String STATE_LOCATION = "state_location";
    private static final String ALL_CAMBODIA = "All Cambodia";
    private static final long SEARCH_DEBOUNCE_MS = 400L;
    private static final int SCROLL_LOAD_MORE_THRESHOLD_PX = 320;

    private static final int SORT_RECOMMENDED = 0;
    private static final int SORT_RATING = 1;
    private static final int SORT_PRICE_LOW = 2;
    private static final int SORT_PRICE_HIGH = 3;

    private final List<Destination> filteredDestinations = new ArrayList<>();
    private final List<Destination> serverFilteredItems = new ArrayList<>();
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearchRunnable;

    private DestinationAdapter destinationAdapter;
    private CategoryAdapter categoryAdapter;
    private TextView tvPlacesCount;
    private ImageView ivAvatar;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private ImageButton btnFilter;
    private ImageButton btnGridView;
    private ImageButton btnListView;
    private RecyclerView rvDestinations;
    private RecyclerView rvCategories;
    private View layoutEmptyState;
    private View layoutLoadMore;
    private ProgressBar progressLoadMore;
    private View skeletonExplore;
    private View contentExplore;
    private SwipeRefreshLayout swipeRefresh;
    private NestedScrollView nestedScrollView;
    private View pillNewFeed;
    private FavoriteActionHelper favoriteActionHelper;

    private String selectedCategoryKey = "All";
    private String searchQuery = "";
    private boolean isGridMode = true;
    private int sortOption = SORT_RECOMMENDED;
    private boolean savedOnly = false;
    private String selectedLocation = ALL_CAMBODIA;

    private boolean suppressSearchTrigger = false;
    private boolean hasServerFilteredResult = false;
    private int filteredCurrentPage = 1;
    private int filteredTotal = 0;
    private boolean filteredHasMore = false;
    private boolean isLoadingMore = false;
    private int filterRequestSeq = 0;

    /** Category requested before the view existed (e.g. Home's "See All" food button). */
    @Nullable
    private String pendingCategoryKey;

    public TravellerExploreFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_traveller_explore, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        DestinationRepository.init(requireContext());

        if (savedInstanceState != null) {
            selectedCategoryKey = savedInstanceState.getString(STATE_CATEGORY, "All");
            searchQuery = savedInstanceState.getString(STATE_QUERY, "");
            isGridMode = savedInstanceState.getBoolean(STATE_GRID_MODE, true);
            sortOption = savedInstanceState.getInt(STATE_SORT_OPTION, SORT_RECOMMENDED);
            savedOnly = savedInstanceState.getBoolean(STATE_SAVED_ONLY, false);
            selectedLocation = savedInstanceState.getString(STATE_LOCATION, ALL_CAMBODIA);
        }

        tvPlacesCount = view.findViewById(R.id.tvPlacesCount);
        ivAvatar = view.findViewById(R.id.ivAvatar);
        etSearch = view.findViewById(R.id.etSearch);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        btnGridView = view.findViewById(R.id.btnGridView);
        btnListView = view.findViewById(R.id.btnListView);
        rvDestinations = view.findViewById(R.id.rvDestinations);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        layoutLoadMore = view.findViewById(R.id.layoutLoadMore);
        progressLoadMore = view.findViewById(R.id.progressLoadMore);
        skeletonExplore = view.findViewById(R.id.skeletonExplore);
        contentExplore = view.findViewById(R.id.contentExplore);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        pillNewFeed = view.findViewById(R.id.pillNewFeed);
        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(() -> {
                swipeRefresh.setRefreshing(false);
                loadInitialData(true);
            });
        }

        nestedScrollView = view.findViewById(R.id.nestedScrollView);
        KeyboardUtils.setupFormKeyboardAvoidance(nestedScrollView);
        nestedScrollView.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, scrollX, scrollY, oldX, oldY) -> {
                    if (scrollY > oldY) {
                        View child = v.getChildAt(0);
                        if (child != null) {
                            int distanceToBottom = child.getBottom() - (v.getHeight() + scrollY);
                            if (distanceToBottom <= SCROLL_LOAD_MORE_THRESHOLD_PX) {
                                loadNextPageIfNeeded();
                            }
                        }
                    }
                });

        if (layoutLoadMore != null) {
            layoutLoadMore.setOnClickListener(v -> {
                if (!isLoadingMore && hasMoreForActiveMode()) {
                    loadNextPageIfNeeded();
                }
            });
        }

        btnFilter = view.findViewById(R.id.btnFilter);
        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View cardAvatar = view.findViewById(R.id.cardAvatar);
        View btnResetEmpty = view.findViewById(R.id.btnResetEmpty);
        rvCategories = view.findViewById(R.id.rvCategories);

        UserUiHelper.bindAvatar(requireContext(), ivAvatar);

        rvCategories.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        categoryAdapter = new CategoryAdapter(
                new ArrayList<>(DestinationRepository.getInstance().getCategoryChips()),
                selectedCategoryKey,
                category -> {
                    selectedCategoryKey = category.getKey();
                    onFilterQueryChanged(true);
                }
        );
        rvCategories.setAdapter(categoryAdapter);

        getParentFragmentManager().setFragmentResultListener(
                TravellerDestinationDetailFragment.RESULT_BOOKMARK_KEY,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    if (destinationAdapter != null) {
                        applyFilters();
                    }
                }
        );

        favoriteActionHelper = new FavoriteActionHelper(this, view);

        rvDestinations.setLayoutManager(new LinearLayoutManager(requireContext()));
        destinationAdapter = new DestinationAdapter(
                filteredDestinations,
                new DestinationAdapter.OnDestinationActionListener() {
                    @Override
                    public void onDestinationClicked(Destination destination) {
                        if (favoriteActionHelper != null) {
                            favoriteActionHelper.dismiss();
                        }
                        openDestinationDetail(destination);
                    }

                    @Override
                    public void onBookmarkToggled(Destination destination, int position) {
                        if (favoriteActionHelper != null) {
                            favoriteActionHelper.handleDestinationLoveToggle(
                                    destination,
                                    savedOnly,
                                    TravellerExploreFragment.this::applyFilters
                            );
                        }
                    }
                }
        );
        rvDestinations.setAdapter(destinationAdapter);

        updateViewModeToggle(isGridMode);
        btnGridView.setOnClickListener(v -> updateViewModeToggle(true));
        btnListView.setOnClickListener(v -> updateViewModeToggle(false));

        if (!searchQuery.isEmpty()) {
            suppressSearchTrigger = true;
            etSearch.setText(searchQuery);
            etSearch.setSelection(searchQuery.length());
            btnClearSearch.setVisibility(View.VISIBLE);
            suppressSearchTrigger = false;
        }
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (suppressSearchTrigger) {
                    return;
                }
                searchQuery = s == null ? "" : s.toString().trim();
                btnClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                onFilterQueryChanged(false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                etSearch.clearFocus();
                KeyboardUtils.hideKeyboard(etSearch);
                onFilterQueryChanged(true);
                return true;
            }
            return false;
        });
        btnClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            onFilterQueryChanged(true);
        });

        btnNotification.setOnClickListener(v -> openNotifications());
        cardAvatar.setOnClickListener(v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openProfileTab();
            }
        });
        btnFilter.setOnClickListener(v -> showFilterBottomSheet());
        btnResetEmpty.setOnClickListener(v -> resetAllFilters());

        updateFilterButtonTint();
        SessionManager.getInstance(requireContext())
                .getUserLiveData()
                .observe(getViewLifecycleOwner(), user -> UserUiHelper.bindAvatar(requireContext(), ivAvatar));
        DestinationRepository.getInstance()
                .getDestinationsLiveData()
                .observe(getViewLifecycleOwner(), destinations -> {
                    if (destinationAdapter != null && isDefaultFeedMode()) {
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

        View.OnClickListener refreshFeedListener = v -> {
            if (!NetworkStatusMonitor.getInstance(requireContext()).isConnected()) {
                ActionMessage.showWarning(this, getString(R.string.network_status_still_offline));
                return;
            }
            if (nestedScrollView != null) {
                nestedScrollView.smoothScrollTo(0, 0);
            }
            loadInitialData(true);
        };
        if (pillNewFeed != null) {
            pillNewFeed.setOnClickListener(refreshFeedListener);
        }

        DestinationRepository.getInstance()
                .getFeedStatusLiveData()
                .observe(getViewLifecycleOwner(), this::renderFeedStatus);

        NetworkStatusMonitor.getInstance(requireContext())
                .getNetworkStateLiveData()
                .observe(getViewLifecycleOwner(), netState -> {
                    renderFeedStatus(DestinationRepository.getInstance().getCurrentFeedState());
                    if (netState != null && netState.isJustReconnected()) {
                        DestinationRepository.getInstance().checkForNewFeed(true);
                    }
                });

        applyPendingCategorySelection(false);
        applyFilters();
        loadInitialData(false);
    }

    /**
     * Selects the given category chip. Safe to call before this fragment's view exists: the
     * request is stored and applied as soon as the view is created (see onViewCreated).
     */
    public void selectCategory(@Nullable String categoryKey) {
        if (categoryKey == null || categoryKey.trim().isEmpty()) {
            return;
        }
        pendingCategoryKey = categoryKey;
        if (isAdded() && getView() != null && categoryAdapter != null) {
            applyPendingCategorySelection(true);
        }
    }

    /**
     * Applies a queued category selection and highlights its chip. When {@code reload} is false
     * the caller is about to run its own initial load, so no extra request is issued here.
     */
    private void applyPendingCategorySelection(boolean reload) {
        if (pendingCategoryKey == null) {
            return;
        }
        String categoryKey = pendingCategoryKey;
        pendingCategoryKey = null;
        if (categoryAdapter == null) {
            return;
        }

        selectedCategoryKey = categoryKey;
        // Search, location and saved-only filters would hide the category content requested.
        searchQuery = "";
        savedOnly = false;
        selectedLocation = ALL_CAMBODIA;
        suppressSearchTrigger = true;
        etSearch.setText("");
        suppressSearchTrigger = false;
        btnClearSearch.setVisibility(View.GONE);
        hasServerFilteredResult = false;
        serverFilteredItems.clear();
        filteredHasMore = false;
        updateFilterButtonTint();
        categoryAdapter.setSelectedKey(categoryKey);
        scrollToSelectedCategory(categoryKey);

        if (reload) {
            onFilterQueryChanged(true);
        }
    }

    /**
     * Brings the selected chip into view and returns the feed to the top so the freshly
     * filtered results are visible right after the tab switch.
     */
    private void scrollToSelectedCategory(@NonNull String categoryKey) {
        if (nestedScrollView != null) {
            nestedScrollView.smoothScrollTo(0, 0);
        }
        if (rvCategories == null || categoryAdapter == null) {
            return;
        }
        final int position = categoryAdapter.indexOfKey(categoryKey);
        if (position < 0) {
            return;
        }
        rvCategories.post(() -> {
            RecyclerView.LayoutManager manager = rvCategories.getLayoutManager();
            if (manager instanceof LinearLayoutManager) {
                int edgeOffset = Math.round(24 * getResources().getDisplayMetrics().density);
                ((LinearLayoutManager) manager).scrollToPositionWithOffset(position, edgeOffset);
            } else {
                rvCategories.scrollToPosition(position);
            }
        });
    }

    private void renderFeedStatus(@Nullable DestinationRepository.FeedState feedState) {
        if (!isAdded() || getContext() == null) {
            return;
        }
        DestinationRepository.FeedState effectiveState = feedState;
        if (effectiveState != null
                && !NetworkStatusMonitor.getInstance(requireContext()).isConnected()
                && effectiveState.getStatus() != DestinationRepository.FeedStatus.UPDATING) {
            effectiveState = new DestinationRepository.FeedState(
                    DestinationRepository.FeedStatus.OFFLINE_CACHED,
                    effectiveState.getLastUpdatedAtMs(),
                    0
            );
        }
        FeedStatusUiHelper.render(
                requireContext(),
                effectiveState,
                pillNewFeed
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        UserUiHelper.bindAvatar(requireContext(), ivAvatar);
        if (destinationAdapter != null) {
            applyFilters();
        }
        renderFeedStatus(DestinationRepository.getInstance().getCurrentFeedState());
        DestinationRepository.getInstance().checkForNewFeed(false);
    }

    @Override
    public void onDestroyView() {
        if (favoriteActionHelper != null) {
            favoriteActionHelper.destroy();
            favoriteActionHelper = null;
        }
        super.onDestroyView();
        searchHandler.removeCallbacksAndMessages(null);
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

    private void loadInitialData(boolean forceRefresh) {
        DestinationRepository repo = DestinationRepository.getInstance();
        boolean showSkeleton = !repo.hasLoadedPlacesFromNetwork() && !forceRefresh;
        if (showSkeleton) {
            SkeletonHelper.showSkeleton(skeletonExplore, contentExplore);
        }

        repo.fetchCategories(forceRefresh, (categories, fromNetwork) -> {
            if (isAdded() && fromNetwork && categoryAdapter != null) {
                ensureSelectedCategoryValid(categories);
                categoryAdapter.updateCategories(categories, selectedCategoryKey);
            }
        });

        repo.fetchProvinces(forceRefresh, null);

        if (isDefaultFeedMode()) {
            repo.fetchPlacesFirstPage(forceRefresh, (destinations, fromNetwork, hasMore) -> {
                if (!isAdded()) {
                    return;
                }
                if (swipeRefresh != null && swipeRefresh.isRefreshing()) {
                    swipeRefresh.setRefreshing(false);
                }
                applyFilters();
                SkeletonHelper.hideSkeleton(skeletonExplore, contentExplore, showSkeleton);
            });
        } else {
            if (forceRefresh) {
                repo.fetchPlacesFirstPage(true, null);
            }
            fetchFilteredPage(1, forceRefresh);
            if (showSkeleton) {
                SkeletonHelper.hideSkeleton(skeletonExplore, contentExplore, false);
            }
        }

        if (SessionManager.getInstance(requireContext()).isLoggedIn()
                && (forceRefresh || !SavedRepository.getInstance().hasLoadedFavoritesFromNetwork())) {
            SavedRepository.getInstance().fetchFavorites(requireContext(), (saved, fromNetwork) -> {
                if (isAdded() && fromNetwork) {
                    applyFilters();
                }
            });
        }
    }

    private void onFilterQueryChanged(boolean immediate) {
        if (pendingSearchRunnable != null) {
            searchHandler.removeCallbacks(pendingSearchRunnable);
            pendingSearchRunnable = null;
        }

        if (isDefaultFeedMode()) {
            hasServerFilteredResult = false;
            serverFilteredItems.clear();
            filteredHasMore = false;
            applyFilters();
            return;
        }

        hasServerFilteredResult = false;
        applyFilters();

        Runnable task = () -> {
            if (isAdded() && !isDefaultFeedMode()) {
                fetchFilteredPage(1, false);
            }
        };
        if (immediate) {
            task.run();
        } else {
            pendingSearchRunnable = task;
            searchHandler.postDelayed(task, SEARCH_DEBOUNCE_MS);
        }
    }

    private void fetchFilteredPage(int page, boolean forceRefresh) {
        final int requestId = ++filterRequestSeq;
        final Long categoryId = getSelectedCategoryId();
        final String query = searchQuery;

        // Chips without a server id (offline seed data) cannot be filtered by the API, which
        // would return every place under a category highlight, so filter the cache locally.
        if (categoryId == null && !"All".equals(selectedCategoryKey)) {
            isLoadingMore = false;
            hasServerFilteredResult = false;
            filteredHasMore = false;
            serverFilteredItems.clear();
            applyFilters();
            return;
        }

        if (page > 1) {
            isLoadingMore = true;
            updateLoadMoreFooter();
        }

        DestinationRepository.getInstance().fetchFilteredPlaces(
                page,
                query,
                categoryId,
                forceRefresh,
                (items, currentPage, lastPage, total, fromNetwork, hasMore) -> {
                    if (!isAdded() || requestId != filterRequestSeq) {
                        return;
                    }
                    isLoadingMore = false;
                    if (swipeRefresh != null && swipeRefresh.isRefreshing()) {
                        swipeRefresh.setRefreshing(false);
                    }
                    if (!fromNetwork && items.isEmpty() && page > 1) {
                        updateLoadMoreFooter();
                        return;
                    }
                    if (fromNetwork || !items.isEmpty()) {
                        serverFilteredItems.clear();
                        serverFilteredItems.addAll(items);
                        hasServerFilteredResult = true;
                        filteredCurrentPage = currentPage;
                        filteredTotal = total;
                        filteredHasMore = hasMore;
                    } else if (page == 1) {
                        hasServerFilteredResult = false;
                        filteredHasMore = false;
                    }
                    applyFilters();
                }
        );
    }

    private void loadNextPageIfNeeded() {
        if (isLoadingMore || !hasMoreForActiveMode()) {
            return;
        }
        if (isDefaultFeedMode()) {
            isLoadingMore = true;
            updateLoadMoreFooter();
            DestinationRepository.getInstance().loadNextPlacesPage((destinations, fromNetwork, hasMore) -> {
                if (!isAdded()) {
                    return;
                }
                isLoadingMore = false;
                applyFilters();
            });
        } else {
            fetchFilteredPage(filteredCurrentPage + 1, false);
        }
    }

    private boolean isDefaultFeedMode() {
        return "All".equals(selectedCategoryKey) && searchQuery.isEmpty();
    }

    private boolean hasMoreForActiveMode() {
        if (isDefaultFeedMode()) {
            return DestinationRepository.getInstance().hasMorePages();
        }
        return hasServerFilteredResult && filteredHasMore;
    }

    @Nullable
    private Long getSelectedCategoryId() {
        if ("All".equals(selectedCategoryKey)) {
            return null;
        }
        for (CategoryChip chip : DestinationRepository.getInstance().getCategoryChips()) {
            if (selectedCategoryKey.equals(chip.getKey()) && chip.getCategoryId() > 0) {
                return chip.getCategoryId();
            }
        }
        return null;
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
        // A queued request (e.g. Home's "See All" food button) may name the category
        // differently than the server chip, so remap by meaning before dropping the filter.
        if (CategoryAdapter.isFoodCategory(selectedCategoryKey)) {
            for (CategoryChip chip : categories) {
                if (CategoryAdapter.isFoodCategory(chip.getKey())) {
                    selectedCategoryKey = chip.getKey();
                    if (categoryAdapter != null) {
                        categoryAdapter.setSelectedKey(selectedCategoryKey);
                    }
                    onFilterQueryChanged(true);
                    return;
                }
            }
        }
        selectedCategoryKey = "All";
        hasServerFilteredResult = false;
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
        List<Destination> source = (!isDefaultFeedMode() && hasServerFilteredResult)
                ? serverFilteredItems
                : DestinationRepository.getInstance().getDestinations();

        for (Destination destination : source) {
            boolean matchesCategory = (!isDefaultFeedMode() && hasServerFilteredResult)
                    || "All".equals(selectedCategoryKey)
                    || destination.getCategory().equalsIgnoreCase(selectedCategoryKey)
                    || (destination.getRawCategoryName() != null
                    && destination.getRawCategoryName().equalsIgnoreCase(selectedCategoryKey));
            boolean matchesProvince = ALL_CAMBODIA.equals(selectedLocation)
                    || matchesSelectedProvince(destination, selectedLocation);
            boolean matchesSaved = !savedOnly || destination.isBookmarked();
            boolean matchesQuery = (!isDefaultFeedMode() && hasServerFilteredResult)
                    || queryLower.isEmpty()
                    || matchesSearchQuery(destination, queryLower);

            if (matchesCategory && matchesProvince && matchesSaved && matchesQuery) {
                filteredDestinations.add(destination);
            }
        }

        sortFilteredDestinations();
        destinationAdapter.notifyDataSetChanged();

        int badgeCount;
        if (ALL_CAMBODIA.equals(selectedLocation) && !savedOnly) {
            if (isDefaultFeedMode()) {
                badgeCount = Math.max(filteredDestinations.size(), DestinationRepository.getInstance().getTotalPlaces());
            } else if (hasServerFilteredResult) {
                badgeCount = Math.max(filteredDestinations.size(), filteredTotal);
            } else {
                badgeCount = filteredDestinations.size();
            }
        } else {
            badgeCount = filteredDestinations.size();
        }
        tvPlacesCount.setText(badgeCount == 1
                ? getString(R.string.traveller_place_count_single)
                : getString(R.string.traveller_places_count_format, badgeCount));

        boolean isEmpty = filteredDestinations.isEmpty();
        rvDestinations.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        updateLoadMoreFooter();
    }

    private void updateLoadMoreFooter() {
        if (layoutLoadMore == null || progressLoadMore == null || getContext() == null) {
            return;
        }
        if (isLoadingMore) {
            layoutLoadMore.setVisibility(View.VISIBLE);
            progressLoadMore.setVisibility(View.VISIBLE);
        } else {
            layoutLoadMore.setVisibility(View.GONE);
            progressLoadMore.setVisibility(View.GONE);
        }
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



    private void resetAllFilters() {
        selectedCategoryKey = "All";
        selectedLocation = ALL_CAMBODIA;
        sortOption = SORT_RECOMMENDED;
        savedOnly = false;
        hasServerFilteredResult = false;
        serverFilteredItems.clear();
        filteredHasMore = false;
        updateFilterButtonTint();
        categoryAdapter.setSelectedKey("All");
        if (etSearch.getText() != null && etSearch.getText().length() > 0) {
            suppressSearchTrigger = true;
            etSearch.setText("");
            suppressSearchTrigger = false;
            searchQuery = "";
            btnClearSearch.setVisibility(View.GONE);
        }
        applyFilters();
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
