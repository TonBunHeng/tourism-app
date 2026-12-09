package com.example.smarttourismapp.ui.traveller;

import com.example.smarttourismapp.ui.traveller.account.HelpCenterFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.booking.BookingsFragment;
import com.example.smarttourismapp.ui.traveller.discover.BusinessDetailFragment;
import com.example.smarttourismapp.ui.traveller.discover.DiscoverListFragment;
import com.example.smarttourismapp.ui.traveller.discover.EventDetailFragment;
import com.example.smarttourismapp.ui.traveller.discover.PlanAndBookFragment;
import com.example.smarttourismapp.ui.traveller.discover.TourDetailFragment;
import com.example.smarttourismapp.ui.traveller.trips.TripsFragment;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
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
import android.widget.LinearLayout;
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
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.data.remote.NetworkStatusMonitor;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.data.repository.NotificationRepository;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.ui.adapters.CategoryAdapter;
import com.example.smarttourismapp.ui.adapters.DestinationAdapter;
import com.example.smarttourismapp.ui.adapters.FoodHighlightAdapter;
import com.example.smarttourismapp.ui.adapters.HomeShowcaseAdapter;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.loading.ShimmerLayout;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.common.network.FeedStatusUiHelper;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.UserUiHelper;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.gson.JsonObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TravellerHomeFragment extends Fragment {

    private static final String STATE_CATEGORY = "state_home_category";
    private static final String STATE_QUERY = "state_home_query";
    private static final String STATE_GRID_MODE = "state_home_grid_mode";
    private static final String STATE_SORT_OPTION = "state_home_sort_option";
    private static final String STATE_SAVED_ONLY = "state_home_saved_only";
    private static final String STATE_LOCATION = "state_home_location";
    private static final String ALL_CAMBODIA = "All Cambodia";
    /**
     * Server category names are English (e.g. "Food"), so the fallback key stays untranslated
     * even when the UI locale is Khmer or French.
     */
    private static final String FALLBACK_FOOD_CATEGORY_KEY = "Food";
    private static final long SEARCH_DEBOUNCE_MS = 400L;
    private static final int SCROLL_LOAD_MORE_THRESHOLD_PX = 320;
    /** Places shown on the default Home; "See all" opens Explore with the full list. */
    private static final int HOME_PREVIEW_COUNT = 6;

    /**
     * The Must-Try Food row shows a single API page worth of spots.
     */
    private static final int HOME_FOOD_LIMIT = 10;

    /**
     * Same rating-first ordering the Explore screen uses, so the best food spots lead the row.
     */
    private static final Comparator<Destination> FOOD_RATING_COMPARATOR =
            (a, b) -> Double.compare(b.getRating(), a.getRating());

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
    private TextView tvGreeting;
    private TextView tvPlacesCount;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private ImageButton btnFilter;
    private ImageButton btnGridView;
    private ImageButton btnListView;
    private RecyclerView rvDestinations;
    private TextView tvNotificationBadge;
    private View layoutEmptyState;
    private View layoutLoadMore;
    private com.google.android.material.button.MaterialButton btnSeeAllPlaces;
    private ProgressBar progressLoadMore;
    private View skeletonHome;
    private View contentHome;
    private SwipeRefreshLayout swipeRefresh;
    private NestedScrollView nestedScrollView;
    private View pillNewFeed;
    private FavoriteActionHelper favoriteActionHelper;

    private final List<Destination> foodHighlights = new ArrayList<>();
    private FoodHighlightAdapter foodAdapter;
    private RecyclerView rvFoodHighlights;
    private View layoutFoodLoading;
    private TextView tvFoodState;
    private int foodRequestSeq = 0;

    private View layoutWebsiteSections;
    /** Shortcuts and map card: hidden while a search or filter is active so results sit under the chips. */
    private View layoutDiscoverShortcuts;
    private View cardExploreMapView;
    private View sectionHomeTours;
    private final List<HomeShowcaseAdapter.ShowcaseItem> tourShowcaseItems = new ArrayList<>();
    private HomeShowcaseAdapter tourShowcaseAdapter;
    private View sectionHomeEvents;
    private LinearLayout layoutHomeEventsContainer;
    private final List<JsonObject> homeEventObjects = new ArrayList<>();
    private View sectionHomeBusinesses;
    private final List<HomeShowcaseAdapter.ShowcaseItem> businessShowcaseItems = new ArrayList<>();
    private HomeShowcaseAdapter businessShowcaseAdapter;
    private boolean hasLoadedWebsiteSections = false;
    private int websiteSectionsSeq = 0;

    private String selectedCategoryKey = "All";
    private String searchQuery = "";
    private boolean isGridMode = false;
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
        DestinationRepository.init(requireContext());
        NotificationRepository.init(requireContext());

        if (savedInstanceState != null) {
            selectedCategoryKey = savedInstanceState.getString(STATE_CATEGORY, "All");
            searchQuery = savedInstanceState.getString(STATE_QUERY, "");
            isGridMode = savedInstanceState.getBoolean(STATE_GRID_MODE, false);
            sortOption = savedInstanceState.getInt(STATE_SORT_OPTION, SORT_RECOMMENDED);
            savedOnly = savedInstanceState.getBoolean(STATE_SAVED_ONLY, false);
            selectedLocation = savedInstanceState.getString(STATE_LOCATION, ALL_CAMBODIA);
        }

        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvPlacesCount = view.findViewById(R.id.tvPlacesCount);
        etSearch = view.findViewById(R.id.etSearch);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        btnFilter = view.findViewById(R.id.btnFilter);
        btnGridView = view.findViewById(R.id.btnGridView);
        btnListView = view.findViewById(R.id.btnListView);
        rvDestinations = view.findViewById(R.id.rvDestinations);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        layoutLoadMore = view.findViewById(R.id.layoutLoadMore);
        btnSeeAllPlaces = view.findViewById(R.id.btnSeeAllPlaces);
        btnSeeAllPlaces.setOnClickListener(v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openExploreTab();
            }
        });
        progressLoadMore = view.findViewById(R.id.progressLoadMore);
        skeletonHome = view.findViewById(R.id.skeletonHome);
        contentHome = view.findViewById(R.id.contentHome);
        tvNotificationBadge = view.findViewById(R.id.tvNotificationBadge);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        pillNewFeed = view.findViewById(R.id.pillNewFeed);
        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(() -> {
                swipeRefresh.setRefreshing(false);
                loadInitialData(true);
            });
        }

        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View btnViewMapSpots = view.findViewById(R.id.btnViewMapSpots);
        View cardExploreMap = view.findViewById(R.id.cardExploreMap);
        View btnResetEmpty = view.findViewById(R.id.btnResetEmpty);
        TextView tvSeeAllFood = view.findViewById(R.id.tvSeeAllFood);
        RecyclerView rvCategories = view.findViewById(R.id.rvCategories);

        bindUserHeader();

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

        btnResetEmpty.setOnClickListener(v -> resetAllFilters());
        favoriteActionHelper = new FavoriteActionHelper(this, view);

        rvDestinations.setLayoutManager(new LinearLayoutManager(requireContext()));
        destinationAdapter = new DestinationAdapter(filteredDestinations, new DestinationAdapter.OnDestinationActionListener() {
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
                            TravellerHomeFragment.this::applyFilters
                    );
                }
            }
        });
        rvDestinations.setAdapter(destinationAdapter);

        rvFoodHighlights = view.findViewById(R.id.rvFoodHighlights);
        layoutFoodLoading = view.findViewById(R.id.layoutFoodLoading);
        tvFoodState = view.findViewById(R.id.tvFoodState);
        rvFoodHighlights.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        foodAdapter = new FoodHighlightAdapter(
                foodHighlights,
                new FoodHighlightAdapter.OnFoodActionListener() {
                    @Override
                    public void onFoodClicked(Destination food) {
                        if (favoriteActionHelper != null) {
                            favoriteActionHelper.dismiss();
                        }
                        openDestinationDetail(food);
                    }

                    @Override
                    public void onDirectionsClicked(Destination food) {
                        openDirections(food);
                    }
                }
        );
        rvFoodHighlights.setAdapter(foodAdapter);
        tvFoodState.setOnClickListener(v -> {
            if (foodHighlights.isEmpty()) {
                loadFoodHighlights(true);
            }
        });

        updateViewModeToggle(isGridMode);
        btnGridView.setOnClickListener(v -> updateViewModeToggle(true));
        btnListView.setOnClickListener(v -> updateViewModeToggle(false));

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
        btnFilter.setOnClickListener(v -> showFilterBottomSheet());
        btnResetEmpty.setOnClickListener(v -> resetAllFilters());

        View.OnClickListener mapClick = v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openMapTab();
            }
        };
        btnViewMapSpots.setOnClickListener(mapClick);
        cardExploreMap.setOnClickListener(mapClick);
        tvSeeAllFood.setOnClickListener(v -> openFoodCategoryInExplore());
        bindDiscoverShortcuts(view);
        setupWebsiteSections(view);

        updateFilterButtonTint();
        SessionManager.getInstance(requireContext())
                .getUserLiveData()
                .observe(getViewLifecycleOwner(), user -> bindUserHeader());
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

        // Unread count is published by NotificationRepository / the notifications screen,
        // so the bell stays in sync while this screen is visible.
        RealtimeSyncBus.getInstance()
                .getUnreadNotificationsCount()
                .observe(getViewLifecycleOwner(), count ->
                        updateNotificationBadge(count != null ? count : 0));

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

        applyFilters();
        loadInitialData(false);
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
        bindUserHeader();
        if (destinationAdapter != null) {
            applyFilters();
        }
        renderFeedStatus(DestinationRepository.getInstance().getCurrentFeedState());
        DestinationRepository.getInstance().checkForNewFeed(false);
        refreshNotificationBadge(true);
    }

    @Override
    public void onDestroyView() {
        if (favoriteActionHelper != null) {
            favoriteActionHelper.destroy();
            favoriteActionHelper = null;
        }
        tvNotificationBadge = null;
        layoutWebsiteSections = null;
        layoutDiscoverShortcuts = null;
        cardExploreMapView = null;
        sectionHomeTours = null;
        sectionHomeEvents = null;
        layoutHomeEventsContainer = null;
        sectionHomeBusinesses = null;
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
    }

    private void loadInitialData(boolean forceRefresh) {
        DestinationRepository repo = DestinationRepository.getInstance();
        boolean showSkeleton = !repo.hasLoadedPlacesFromNetwork() && !forceRefresh;
        if (showSkeleton) {
            SkeletonHelper.showSkeleton(skeletonHome, contentHome);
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
                SkeletonHelper.hideSkeleton(skeletonHome, contentHome, showSkeleton);
            });
        } else {
            if (forceRefresh) {
                repo.fetchPlacesFirstPage(true, null);
            }
            fetchFilteredPage(1, forceRefresh);
            if (showSkeleton) {
                SkeletonHelper.hideSkeleton(skeletonHome, contentHome, false);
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

        loadFoodHighlights(forceRefresh);
        loadWebsiteSections(forceRefresh);
        if (forceRefresh) {
            // Pull-to-refresh. The first visit is covered by onResume() so only one
            // notification request is issued per visit.
            refreshNotificationBadge(true);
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

        // Immediately filter locally cached items for instant responsiveness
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

        // Chips without a server id (offline seed data) cannot be filtered by the API,
        // so keep filtering the cached destinations locally instead of loading everything.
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
        // The Home preview shows a fixed few places; paging belongs to Explore.
        if (isLoadingMore || isHomePreview() || !hasMoreForActiveMode()) {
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

    /** The plain Home (no search, chip, province or saved filter): a short preview of places. */
    private boolean isHomePreview() {
        return isDefaultFeedMode() && !savedOnly && ALL_CAMBODIA.equals(selectedLocation);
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
        DestinationAdapter.applyLayout(rvDestinations, gridMode);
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
        int matchCount = filteredDestinations.size();
        boolean preview = isHomePreview();
        if (preview && filteredDestinations.size() > HOME_PREVIEW_COUNT) {
            filteredDestinations.subList(HOME_PREVIEW_COUNT, filteredDestinations.size()).clear();
        }
        destinationAdapter.notifyDataSetChanged();

        int badgeCount;
        if (ALL_CAMBODIA.equals(selectedLocation) && !savedOnly) {
            if (isDefaultFeedMode()) {
                badgeCount = Math.max(matchCount, DestinationRepository.getInstance().getTotalPlaces());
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

        boolean showSeeAll = preview && badgeCount > filteredDestinations.size();
        btnSeeAllPlaces.setVisibility(showSeeAll ? View.VISIBLE : View.GONE);
        if (showSeeAll) {
            btnSeeAllPlaces.setText(getString(R.string.ix_home_see_all_places, badgeCount));
        }

        boolean isEmpty = filteredDestinations.isEmpty();
        rvDestinations.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if (layoutWebsiteSections != null) {
            boolean showWebsiteSections = isDefaultFeedMode()
                    && !savedOnly
                    && ALL_CAMBODIA.equals(selectedLocation);
            layoutWebsiteSections.setVisibility(showWebsiteSections ? View.VISIBLE : View.GONE);
            int discoverVisibility = showWebsiteSections ? View.VISIBLE : View.GONE;
            if (layoutDiscoverShortcuts != null) layoutDiscoverShortcuts.setVisibility(discoverVisibility);
            if (cardExploreMapView != null) cardExploreMapView.setVisibility(discoverVisibility);
        }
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

    /**
     * "See All" in the Must-Try Food section hands the user over to Explore with the food
     * category pre-selected, so the full food list is visible immediately.
     */
    private void openFoodCategoryInExplore() {
        if (getActivity() instanceof TravellerMainActivity) {
            ((TravellerMainActivity) getActivity())
                    .openExploreTabWithCategory(resolveFoodCategoryKey());
        }
    }

    /**
     * Prefers the exact chip key already cached from the API so the chip highlights correctly;
     * falls back to the English category name when no categories are cached yet.
     */
    @NonNull
    private String resolveFoodCategoryKey() {
        for (CategoryChip chip : DestinationRepository.getInstance().getCategoryChips()) {
            if (CategoryAdapter.isFoodCategory(chip.getKey())) {
                return chip.getKey();
            }
        }
        return FALLBACK_FOOD_CATEGORY_KEY;
    }

    /**
     * Loads the Must-Try Food row from the API: places of the food category, highest rated
     * first. Falls back to cached food places when the category id or the network is missing.
     */
    private void loadFoodHighlights(boolean forceRefresh) {
        final int requestId = ++foodRequestSeq;
        Long foodCategoryId = resolveFoodCategoryId();
        if (foodCategoryId != null) {
            fetchFoodPlaces(foodCategoryId, forceRefresh, requestId);
            return;
        }

        // Categories are not cached yet: refresh them once to learn the food category id.
        if (foodHighlights.isEmpty()) {
            setFoodLoading(true);
        }
        DestinationRepository.getInstance().fetchCategories(forceRefresh, (categories, fromNetwork) -> {
            if (!isAdded() || requestId != foodRequestSeq) {
                return;
            }
            Long resolvedId = resolveFoodCategoryId();
            if (resolvedId != null) {
                fetchFoodPlaces(resolvedId, false, requestId);
            } else {
                renderFoodHighlights(collectCachedFoodPlaces());
            }
        });
    }

    private void fetchFoodPlaces(long categoryId, boolean forceRefresh, int requestId) {
        if (foodHighlights.isEmpty()) {
            setFoodLoading(true);
        }
        DestinationRepository.getInstance().fetchFilteredPlaces(
                1,
                null,
                categoryId,
                forceRefresh,
                (items, currentPage, lastPage, total, fromNetwork, hasMore) -> {
                    if (!isAdded() || requestId != foodRequestSeq) {
                        return;
                    }
                    if (!fromNetwork && items.isEmpty()) {
                        // Request failed: keep what is on screen, else fall back to the cache.
                        List<Destination> cached = collectCachedFoodPlaces();
                        if (cached.isEmpty()) {
                            showFoodError();
                        } else {
                            renderFoodHighlights(cached);
                        }
                        return;
                    }
                    renderFoodHighlights(items);
                }
        );
    }

    private void renderFoodHighlights(@NonNull List<Destination> items) {
        List<Destination> sorted = new ArrayList<>(items);
        sorted.sort(FOOD_RATING_COMPARATOR);
        if (sorted.size() > HOME_FOOD_LIMIT) {
            sorted = new ArrayList<>(sorted.subList(0, HOME_FOOD_LIMIT));
        }

        foodHighlights.clear();
        foodHighlights.addAll(sorted);
        if (foodAdapter != null) {
            foodAdapter.notifyDataSetChanged();
        }
        setFoodLoading(false);

        boolean isEmpty = foodHighlights.isEmpty();
        if (rvFoodHighlights != null) {
            rvFoodHighlights.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
        if (tvFoodState != null) {
            tvFoodState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
            tvFoodState.setClickable(false);
            tvFoodState.setFocusable(false);
            tvFoodState.setText(R.string.traveller_must_try_food_empty);
        }
    }

    private void showFoodError() {
        foodHighlights.clear();
        if (foodAdapter != null) {
            foodAdapter.notifyDataSetChanged();
        }
        setFoodLoading(false);
        if (rvFoodHighlights != null) {
            rvFoodHighlights.setVisibility(View.GONE);
        }
        if (tvFoodState != null) {
            tvFoodState.setVisibility(View.VISIBLE);
            tvFoodState.setClickable(true);
            tvFoodState.setFocusable(true);
            tvFoodState.setText(R.string.traveller_must_try_food_error);
        }
    }

    private void setFoodLoading(boolean loading) {
        if (layoutFoodLoading == null) {
            return;
        }
        layoutFoodLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (layoutFoodLoading instanceof ShimmerLayout) {
            if (loading) {
                ((ShimmerLayout) layoutFoodLoading).startShimmer();
            } else {
                ((ShimmerLayout) layoutFoodLoading).stopShimmer();
            }
        }
        if (loading) {
            if (rvFoodHighlights != null) {
                rvFoodHighlights.setVisibility(View.GONE);
            }
            if (tvFoodState != null) {
                tvFoodState.setVisibility(View.GONE);
            }
        }
    }

    @Nullable
    private Long resolveFoodCategoryId() {
        for (CategoryChip chip : DestinationRepository.getInstance().getCategoryChips()) {
            if (chip.getCategoryId() > 0 && CategoryAdapter.isFoodCategory(chip.getKey())) {
                return chip.getCategoryId();
            }
        }
        return null;
    }

    @NonNull
    private List<Destination> collectCachedFoodPlaces() {
        List<Destination> matches = new ArrayList<>();
        for (Destination destination : DestinationRepository.getInstance().getDestinations()) {
            if (CategoryAdapter.isFoodCategory(destination.getCategory())
                    || CategoryAdapter.isFoodCategory(destination.getRawCategoryName())) {
                matches.add(destination);
            }
        }
        return matches;
    }

    private void openDirections(@NonNull Destination destination) {
        String uri;
        if (destination.getLatitude() != 0.0 || destination.getLongitude() != 0.0) {
            uri = String.format(
                    Locale.US,
                    "geo:%f,%f?q=%f,%f(%s)",
                    destination.getLatitude(),
                    destination.getLongitude(),
                    destination.getLatitude(),
                    destination.getLongitude(),
                    Uri.encode(destination.getTitle())
            );
        } else {
            uri = "geo:0,0?q=" + Uri.encode(
                    destination.getTitle() + ", " + destination.getProvince() + ", Cambodia");
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)));
        } catch (ActivityNotFoundException e) {
            openDestinationDetail(destination);
        }
    }

    /**
     * Refreshes the bell badge from the backend. The count is also mirrored on
     * {@link RealtimeSyncBus}, which keeps the badge in sync with the notifications screen and
     * the real-time layer without this fragment owning the data.
     */
    private void refreshNotificationBadge(boolean forceRefresh) {
        NotificationRepository.getInstance().fetchUnreadCount(forceRefresh, this::updateNotificationBadge);
    }

    /**
     * @param unreadCount unread notifications, or {@link NotificationRepository#UNKNOWN_UNREAD_COUNT}
     *                    when the count could not be loaded (signed out / offline / error).
     */
    private void updateNotificationBadge(int unreadCount) {
        if (!isAdded() || getView() == null || tvNotificationBadge == null) {
            return;
        }
        if (unreadCount <= 0) {
            tvNotificationBadge.setVisibility(View.GONE);
            return;
        }
        tvNotificationBadge.setText(unreadCount > 99
                ? getString(R.string.traveller_notification_badge_overflow)
                : String.valueOf(unreadCount));
        tvNotificationBadge.setVisibility(View.VISIBLE);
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

    /** Shortcut tiles and "Show all" navigation to the Plan & book screen. */
    private void bindDiscoverShortcuts(@NonNull View root) {
        root.findViewById(R.id.tileTours).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_TOURS)));
        root.findViewById(R.id.tileGuides).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_GUIDES)));
        root.findViewById(R.id.tileEvents).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_EVENTS)));
        root.findViewById(R.id.tileBusinesses).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_BUSINESSES)));
        root.findViewById(R.id.tileGallery).setOnClickListener(v ->
                TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_GALLERIES)));
        root.findViewById(R.id.tileTrips).setOnClickListener(v ->
                TravellerNav.pushSignedIn(this, new TripsFragment()));
        root.findViewById(R.id.tileBookings).setOnClickListener(v ->
                TravellerNav.pushSignedIn(this, new BookingsFragment()));

        root.findViewById(R.id.tileMore).setOnClickListener(v ->
                TravellerNav.push(this, PlanAndBookFragment.newInstance()));
        layoutDiscoverShortcuts = root.findViewById(R.id.layoutDiscoverShortcuts);
        cardExploreMapView = root.findViewById(R.id.cardExploreMap);
    }

    private void setupWebsiteSections(@NonNull View root) {
        layoutWebsiteSections = root.findViewById(R.id.layoutWebsiteSections);
        sectionHomeTours = root.findViewById(R.id.sectionHomeTours);
        sectionHomeEvents = root.findViewById(R.id.sectionHomeEvents);
        layoutHomeEventsContainer = root.findViewById(R.id.layoutHomeEventsContainer);
        sectionHomeBusinesses = root.findViewById(R.id.sectionHomeBusinesses);

        RecyclerView rvHomeTours = root.findViewById(R.id.rvHomeTours);
        if (rvHomeTours != null) {
            rvHomeTours.setLayoutManager(
                    new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
            tourShowcaseAdapter = new HomeShowcaseAdapter(tourShowcaseItems, item -> {
                if (favoriteActionHelper != null) {
                    favoriteActionHelper.dismiss();
                }
                TravellerNav.push(this, TourDetailFragment.newInstance(item.id));
            });
            rvHomeTours.setAdapter(tourShowcaseAdapter);
        }

        View tvSeeAllTours = root.findViewById(R.id.tvSeeAllTours);
        if (tvSeeAllTours != null) {
            tvSeeAllTours.setOnClickListener(v ->
                    TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_TOURS)));
        }

        View tvSeeAllEvents = root.findViewById(R.id.tvSeeAllEvents);
        if (tvSeeAllEvents != null) {
            tvSeeAllEvents.setOnClickListener(v ->
                    TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_EVENTS)));
        }

        RecyclerView rvHomeBusinesses = root.findViewById(R.id.rvHomeBusinesses);
        if (rvHomeBusinesses != null) {
            rvHomeBusinesses.setLayoutManager(
                    new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
            businessShowcaseAdapter = new HomeShowcaseAdapter(businessShowcaseItems, item -> {
                if (favoriteActionHelper != null) {
                    favoriteActionHelper.dismiss();
                }
                TravellerNav.push(this, BusinessDetailFragment.newInstance(item.id));
            });
            rvHomeBusinesses.setAdapter(businessShowcaseAdapter);
        }

        View tvSeeAllBusinesses = root.findViewById(R.id.tvSeeAllBusinesses);
        if (tvSeeAllBusinesses != null) {
            tvSeeAllBusinesses.setOnClickListener(v ->
                    TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_BUSINESSES)));
        }

        View.OnClickListener openAiChat = v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openChatTab();
            }
        };
        View cardAi = root.findViewById(R.id.cardHomeAiAssistant);
        View btnAi = root.findViewById(R.id.btnHomeAiChat);
        if (cardAi != null) {
            cardAi.setOnClickListener(openAiChat);
        }
        if (btnAi != null) {
            btnAi.setOnClickListener(openAiChat);
        }

        View btnSupport = root.findViewById(R.id.btnHomeTipsSupport);
        if (btnSupport != null) {
            btnSupport.setOnClickListener(v -> TravellerNav.push(this, HelpCenterFragment.newInstance()));
        }

        View rowTouristPolice = root.findViewById(R.id.rowHotlineTouristPolice);
        if (rowTouristPolice != null) {
            rowTouristPolice.setOnClickListener(v -> dialHotline("+855313222117"));
        }
        View rowPolice = root.findViewById(R.id.rowHotlinePolice);
        if (rowPolice != null) {
            rowPolice.setOnClickListener(v -> dialHotline("117"));
        }
        View rowAmbulance = root.findViewById(R.id.rowHotlineAmbulance);
        if (rowAmbulance != null) {
            rowAmbulance.setOnClickListener(v -> dialHotline("119"));
        }
    }

    private void loadWebsiteSections(boolean forceRefresh) {
        if (!forceRefresh && hasLoadedWebsiteSections
                && (!tourShowcaseItems.isEmpty() || !homeEventObjects.isEmpty() || !businessShowcaseItems.isEmpty())) {
            renderHomeTours();
            renderHomeEvents();
            renderHomeBusinesses();
            return;
        }
        final int requestId = ++websiteSectionsSeq;
        hasLoadedWebsiteSections = true;

        Map<String, String> toursQuery = new HashMap<>();
        toursQuery.put("per_page", "6");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getTours(toursQuery), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                if (!isAdded() || requestId != websiteSectionsSeq) {
                    return;
                }
                tourShowcaseItems.clear();
                for (JsonObject o : Json.list(JsonCall.data(body), "tours", "data", "items")) {
                    long id = Json.id(o);
                    if (id <= 0) {
                        continue;
                    }
                    String duration = Json.str(o, "duration");
                    if (duration.isEmpty()) {
                        int days = Json.integer(o, "durationDays", "duration_days");
                        if (days > 0) {
                            duration = days + " Days";
                        }
                    }
                    String location = Json.str(o, "province", "destination");
                    if (location.isEmpty()) {
                        location = "Cambodia";
                    }
                    String desc = Json.str(o, "description");
                    if (desc.isEmpty()) {
                        desc = getString(R.string.home_tour_default_desc);
                    }
                    double price = Json.num(o, "price");
                    String priceLabel = price > 0
                            ? Json.money(price, Json.str(o, "currency")) + " " + getString(R.string.home_per_person)
                            : getString(R.string.home_event_free);
                    tourShowcaseItems.add(new HomeShowcaseAdapter.ShowcaseItem(
                            id,
                            Json.str(o, "title", "name"),
                            location,
                            desc,
                            duration,
                            Json.num(o, "rating"),
                            priceLabel,
                            getString(R.string.home_tour_view),
                            Json.str(o, "image", "image_url")
                    ));
                }
                renderHomeTours();
            }

            @Override
            public void onError(@NonNull String message) {
                if (isAdded() && requestId == websiteSectionsSeq) {
                    renderHomeTours();
                }
            }
        });

        Map<String, String> eventsQuery = new HashMap<>();
        eventsQuery.put("per_page", "4");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getEvents(eventsQuery), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                if (!isAdded() || requestId != websiteSectionsSeq) {
                    return;
                }
                List<JsonObject> raw = Json.list(JsonCall.data(body), "events", "data", "items");
                raw.sort((a, b) -> {
                    boolean aPhare = Json.str(a, "title").toLowerCase(Locale.US).contains("phare circus");
                    boolean bPhare = Json.str(b, "title").toLowerCase(Locale.US).contains("phare circus");
                    return Boolean.compare(bPhare, aPhare);
                });
                homeEventObjects.clear();
                for (int i = 0; i < raw.size() && i < 2; i++) {
                    homeEventObjects.add(raw.get(i));
                }
                renderHomeEvents();
            }

            @Override
            public void onError(@NonNull String message) {
                if (isAdded() && requestId == websiteSectionsSeq) {
                    renderHomeEvents();
                }
            }
        });

        Map<String, String> bizQuery = new HashMap<>();
        bizQuery.put("per_page", "6");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getBusinesses(bizQuery), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                if (!isAdded() || requestId != websiteSectionsSeq) {
                    return;
                }
                businessShowcaseItems.clear();
                for (JsonObject o : Json.list(JsonCall.data(body), "businesses", "data", "items")) {
                    long id = Json.id(o);
                    if (id <= 0) {
                        continue;
                    }
                    String location = Json.str(o, "province", "address");
                    if (location.isEmpty()) {
                        location = "Cambodia";
                    }
                    String desc = Json.str(o, "description");
                    if (desc.isEmpty()) {
                        desc = getString(R.string.home_business_default_desc);
                    }
                    String priceRange = Json.str(o, "price_range");
                    if (priceRange.isEmpty()) {
                        priceRange = "$$";
                    }
                    businessShowcaseItems.add(new HomeShowcaseAdapter.ShowcaseItem(
                            id,
                            Json.str(o, "name", "title"),
                            location,
                            desc,
                            Json.str(o, "category"),
                            Json.num(o, "rating"),
                            priceRange,
                            getString(R.string.home_business_details),
                            Json.str(o, "cover_image_url", "image_url", "image")
                    ));
                }
                renderHomeBusinesses();
            }

            @Override
            public void onError(@NonNull String message) {
                if (isAdded() && requestId == websiteSectionsSeq) {
                    renderHomeBusinesses();
                }
            }
        });
    }

    private void renderHomeTours() {
        if (sectionHomeTours == null || tourShowcaseAdapter == null) {
            return;
        }
        tourShowcaseAdapter.notifyDataSetChanged();
        sectionHomeTours.setVisibility(tourShowcaseItems.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void renderHomeBusinesses() {
        if (sectionHomeBusinesses == null || businessShowcaseAdapter == null) {
            return;
        }
        businessShowcaseAdapter.notifyDataSetChanged();
        sectionHomeBusinesses.setVisibility(businessShowcaseItems.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void renderHomeEvents() {
        if (sectionHomeEvents == null || layoutHomeEventsContainer == null || !isAdded()) {
            return;
        }
        layoutHomeEventsContainer.removeAllViews();
        if (homeEventObjects.isEmpty()) {
            sectionHomeEvents.setVisibility(View.GONE);
            return;
        }
        sectionHomeEvents.setVisibility(View.VISIBLE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (JsonObject event : homeEventObjects) {
            View card = inflater.inflate(R.layout.item_home_event_card, layoutHomeEventsContainer, false);
            TextView tvMonth = card.findViewById(R.id.tvEventMonth);
            TextView tvDay = card.findViewById(R.id.tvEventDay);
            TextView tvTitle = card.findViewById(R.id.tvEventTitle);
            TextView tvCategory = card.findViewById(R.id.tvEventCategory);
            TextView tvLocation = card.findViewById(R.id.tvEventLocation);
            TextView tvDesc = card.findViewById(R.id.tvEventDesc);
            TextView tvPrice = card.findViewById(R.id.tvEventPrice);

            String[] dateParts = formatEventDateBadge(Json.str(event, "start_date", "date"));
            tvMonth.setText(dateParts[0]);
            tvDay.setText(dateParts[1]);
            tvTitle.setText(Json.str(event, "title", "name"));

            String cat = Json.str(event, "category");
            tvCategory.setText(cat.isEmpty() ? getString(R.string.home_event_default_category) : cat);

            String location = Json.str(event, "location", "province");
            tvLocation.setText(location.isEmpty() ? "Cambodia" : location);

            String desc = Json.str(event, "description");
            tvDesc.setText(desc.isEmpty() ? getString(R.string.home_event_default_desc) : desc);

            double price = Json.num(event, "price");
            tvPrice.setText(price > 0
                    ? Json.money(price, Json.str(event, "currency"))
                    : getString(R.string.home_event_free));

            long eventId = Json.id(event);
            card.setOnClickListener(v -> {
                if (eventId > 0) {
                    TravellerNav.push(this, EventDetailFragment.newInstance(eventId));
                } else {
                    TravellerNav.push(this, DiscoverListFragment.newInstance(DiscoverListFragment.KIND_EVENTS));
                }
            });
            layoutHomeEventsContainer.addView(card);
        }
    }

    @NonNull
    private String[] formatEventDateBadge(@NonNull String rawDate) {
        String iso = Json.date(rawDate);
        if (iso.length() == 10) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                Date parsed = parser.parse(iso);
                if (parsed != null) {
                    String month = new SimpleDateFormat("MMM", Locale.US).format(parsed).toUpperCase(Locale.US);
                    String day = new SimpleDateFormat("d", Locale.US).format(parsed);
                    return new String[]{month, day};
                }
            } catch (Exception ignored) {
            }
        }
        return new String[]{"TBA", "--"};
    }

    private void dialHotline(@NonNull String number) {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number)));
        } catch (ActivityNotFoundException ignored) {
        }
    }
}
