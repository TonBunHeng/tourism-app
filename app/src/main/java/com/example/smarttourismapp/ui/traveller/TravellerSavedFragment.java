package com.example.smarttourismapp.ui.traveller;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.SavedCollection;
import com.example.smarttourismapp.model.SavedPlace;
import com.example.smarttourismapp.ui.adapters.SavedCollectionAdapter;
import com.example.smarttourismapp.ui.adapters.SavedFilterChipAdapter;
import com.example.smarttourismapp.ui.adapters.SavedPlaceAdapter;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.UserUiHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TravellerSavedFragment extends Fragment {

    private static final String STATE_CATEGORY = "state_saved_category";
    private static final String STATE_LOCATION = "state_saved_location";
    private static final String STATE_QUERY = "state_saved_query";
    private static final String ALL_CAMBODIA = "All Cambodia";

    private final List<SavedCollection> collections = new ArrayList<>();
    private final List<CategoryChip> categoryChips = new ArrayList<>();
    private final List<SavedPlace> filteredPlaces = new ArrayList<>();

    private SavedCollectionAdapter collectionAdapter;
    private SavedFilterChipAdapter chipAdapter;
    private SavedPlaceAdapter placeAdapter;

    private TextView tvLocation;
    private TextView tvSeeAllCollections;
    private ImageView ivAvatar;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private RecyclerView rvSavedPlaces;
    private View layoutEmptyState;
    private TextView tvEmptyTitle;
    private TextView tvEmptySubtitle;
    private View skeletonSaved;
    private View contentSaved;
    private SwipeRefreshLayout swipeRefresh;

    // Floating Unsave Banner & Countdown State
    private View floatingUnsaveBanner;
    private TextView tvUnsaveStatus;
    private TextView tvUndoUnsave;
    private SavedPlace pendingUnsavePlace = null;
    private int pendingUnsavePosition = -1;
    private int countdownSeconds = 5;
    private final Handler countdownHandler = new Handler(Looper.getMainLooper());
    private Runnable countdownRunnable;

    private String selectedCategoryKey = SavedRepository.CATEGORY_ALL;
    private String selectedLocation = ALL_CAMBODIA;
    private String searchQuery = "";

    public TravellerSavedFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_traveller_saved, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (savedInstanceState != null) {
            selectedCategoryKey = savedInstanceState.getString(STATE_CATEGORY, SavedRepository.CATEGORY_ALL);
            selectedLocation = savedInstanceState.getString(STATE_LOCATION, ALL_CAMBODIA);
            searchQuery = savedInstanceState.getString(STATE_QUERY, "");
        }

        tvLocation = view.findViewById(R.id.tvLocation);
        tvSeeAllCollections = view.findViewById(R.id.tvSeeAllCollections);
        ivAvatar = view.findViewById(R.id.ivAvatar);
        etSearch = view.findViewById(R.id.etSearch);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        rvSavedPlaces = view.findViewById(R.id.rvSavedPlaces);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = view.findViewById(R.id.tvEmptySubtitle);
        skeletonSaved = view.findViewById(R.id.skeletonSaved);
        contentSaved = view.findViewById(R.id.contentSaved);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);

        floatingUnsaveBanner = view.findViewById(R.id.floatingUnsaveBanner);
        tvUnsaveStatus = view.findViewById(R.id.tvUnsaveStatus);
        tvUndoUnsave = view.findViewById(R.id.tvUndoUnsave);

        if (tvUndoUnsave != null) {
            tvUndoUnsave.setOnClickListener(v -> cancelUnsaveAndRestore());
        }

        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(() -> {
                swipeRefresh.setRefreshing(false);
                commitPendingUnsave();
                SkeletonHelper.showSkeleton(skeletonSaved, contentSaved);
                DestinationRepository.getInstance().fetchProvinces(true, null);
                if (SessionManager.getInstance(requireContext()).isLoggedIn()) {
                    DestinationRepository.getInstance().fetchPlaces(true, null);
                    fetchFavoritesFromServer(true);
                } else {
                    DestinationRepository.getInstance().fetchPlaces(true, (destinations, fromNetwork) -> {
                        if (isAdded()) {
                            refreshSavedData();
                            SkeletonHelper.hideSkeleton(skeletonSaved, contentSaved, true);
                        }
                    });
                }
            });
        }

        NestedScrollView nestedScrollView = view.findViewById(R.id.nestedScrollView);
        KeyboardUtils.setupFormKeyboardAvoidance(nestedScrollView);

        View locationRow = view.findViewById(R.id.locationRow);
        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View cardAvatar = view.findViewById(R.id.cardAvatar);
        TextView btnNewCollection = view.findViewById(R.id.btnNewCollection);
        View btnExploreEmpty = view.findViewById(R.id.btnExploreEmpty);
        RecyclerView rvCollections = view.findViewById(R.id.rvCollections);
        RecyclerView rvSavedCategories = view.findViewById(R.id.rvSavedCategories);

        UserUiHelper.bindAvatar(requireContext(), ivAvatar);
        tvLocation.setText(selectedLocation);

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
                applyCategoryFilter();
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

        getParentFragmentManager().setFragmentResultListener(
                TravellerDestinationDetailFragment.RESULT_BOOKMARK_KEY,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> refreshSavedData()
        );

        rvCollections.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        new PagerSnapHelper().attachToRecyclerView(rvCollections);
        collectionAdapter = new SavedCollectionAdapter(collections, collection ->
                ActionMessage.showInfo(this, collection.getTitle() + " • " + collection.getSpotCount() + " spots")
        );
        rvCollections.setAdapter(collectionAdapter);

        rvSavedCategories.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        chipAdapter = new SavedFilterChipAdapter(categoryChips, selectedCategoryKey, chip -> {
            selectedCategoryKey = chip.getKey();
            applyCategoryFilter();
        });
        rvSavedCategories.setAdapter(chipAdapter);

        rvSavedPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        placeAdapter = new SavedPlaceAdapter(filteredPlaces, new SavedPlaceAdapter.OnSavedPlaceListener() {
            @Override
            public void onPlaceClicked(SavedPlace place) {
                commitPendingUnsave();
                openDestinationDetail(place);
            }

            @Override
            public void onHeartToggled(SavedPlace place, int position) {
                if (place.isSaved()) {
                    startUnsaveCountdown(place, position);
                } else {
                    if (pendingUnsavePlace == place) {
                        cancelUnsaveAndRestore();
                    } else {
                        place.setSaved(true);
                        SavedRepository.getInstance().toggleSaved(requireContext(), place);
                        if (placeAdapter != null) {
                            placeAdapter.notifyItemChanged(position);
                        }
                    }
                }
            }
        });
        rvSavedPlaces.setAdapter(placeAdapter);

        locationRow.setOnClickListener(v -> showLocationPicker());
        btnNotification.setOnClickListener(v -> openNotifications());
        cardAvatar.setOnClickListener(v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openProfileTab();
            }
        });
        btnNewCollection.setOnClickListener(v -> showCreateCollectionDialog());
        tvSeeAllCollections.setOnClickListener(v -> showAllCollectionsDialog());
        btnExploreEmpty.setOnClickListener(v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openExploreTab();
            }
        });

        SessionManager.getInstance(requireContext())
                .getUserLiveData()
                .observe(getViewLifecycleOwner(), user -> UserUiHelper.bindAvatar(requireContext(), ivAvatar));
        SavedRepository.getInstance()
                .getSavedPlacesLiveData()
                .observe(getViewLifecycleOwner(), savedPlaces -> {
                    if (placeAdapter != null) {
                        refreshSavedData();
                    }
                });
        DestinationRepository.getInstance()
                .getDestinationsLiveData()
                .observe(getViewLifecycleOwner(), destinations -> {
                    if (placeAdapter != null) {
                        refreshSavedData();
                    }
                });

        boolean shouldShowSkeleton = SessionManager.getInstance(requireContext()).isLoggedIn()
                && !SavedRepository.getInstance().hasLoadedFavoritesFromNetwork();
        if (shouldShowSkeleton) {
            SkeletonHelper.showSkeleton(skeletonSaved, contentSaved);
        } else {
            refreshSavedData();
        }
        fetchFavoritesFromServer(shouldShowSkeleton);
        DestinationRepository.getInstance().fetchProvinces(false, null);
    }

    private void startUnsaveCountdown(@NonNull SavedPlace place, int position) {
        if (pendingUnsavePlace != null && pendingUnsavePlace != place) {
            commitPendingUnsave();
        }

        pendingUnsavePlace = place;
        pendingUnsavePosition = position;
        countdownSeconds = 5;

        place.setSaved(false);
        if (placeAdapter != null) {
            placeAdapter.notifyItemChanged(position);
        }

        if (floatingUnsaveBanner != null && tvUnsaveStatus != null) {
            tvUnsaveStatus.setText(String.format(Locale.US, "Removed %s (%ds)", place.getTitle(), countdownSeconds));
            showFloatingBanner();
        }

        if (countdownRunnable != null) {
            countdownHandler.removeCallbacks(countdownRunnable);
        }

        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                countdownSeconds--;
                if (countdownSeconds > 0) {
                    if (tvUnsaveStatus != null && pendingUnsavePlace != null) {
                        tvUnsaveStatus.setText(String.format(Locale.US, "Removed %s (%ds)", pendingUnsavePlace.getTitle(), countdownSeconds));
                    }
                    countdownHandler.postDelayed(this, 1000L);
                } else {
                    commitPendingUnsave();
                }
            }
        };

        countdownHandler.postDelayed(countdownRunnable, 1000L);
    }

    private void cancelUnsaveAndRestore() {
        if (countdownRunnable != null) {
            countdownHandler.removeCallbacks(countdownRunnable);
            countdownRunnable = null;
        }
        hideFloatingBanner();

        if (pendingUnsavePlace != null) {
            pendingUnsavePlace.setSaved(true);
            if (placeAdapter != null) {
                placeAdapter.notifyItemChanged(pendingUnsavePosition);
            }
            pendingUnsavePlace = null;
            pendingUnsavePosition = -1;
        }
    }

    private void commitPendingUnsave() {
        if (countdownRunnable != null) {
            countdownHandler.removeCallbacks(countdownRunnable);
            countdownRunnable = null;
        }
        hideFloatingBanner();

        if (pendingUnsavePlace != null) {
            SavedPlace placeToCommit = pendingUnsavePlace;
            pendingUnsavePlace = null;
            pendingUnsavePosition = -1;

            SavedRepository.getInstance().toggleSaved(requireContext(), placeToCommit);
            refreshSavedData();
        }
    }

    private void showFloatingBanner() {
        if (floatingUnsaveBanner == null) return;
        floatingUnsaveBanner.animate().cancel();
        if (floatingUnsaveBanner.getVisibility() != View.VISIBLE) {
            floatingUnsaveBanner.setAlpha(0f);
            floatingUnsaveBanner.setTranslationY(40f * getResources().getDisplayMetrics().density);
            floatingUnsaveBanner.setVisibility(View.VISIBLE);
            floatingUnsaveBanner.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(240L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            floatingUnsaveBanner.setAlpha(1f);
            floatingUnsaveBanner.setTranslationY(0f);
        }
    }

    private void hideFloatingBanner() {
        if (floatingUnsaveBanner == null || floatingUnsaveBanner.getVisibility() != View.VISIBLE) return;
        floatingUnsaveBanner.animate().cancel();
        float offset = 40f * getResources().getDisplayMetrics().density;
        floatingUnsaveBanner.animate()
                .translationY(offset)
                .alpha(0f)
                .setDuration(200L)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    floatingUnsaveBanner.setVisibility(View.GONE);
                    floatingUnsaveBanner.setAlpha(1f);
                    floatingUnsaveBanner.setTranslationY(0f);
                })
                .start();
    }

    @Override
    public void onResume() {
        super.onResume();
        UserUiHelper.bindAvatar(requireContext(), ivAvatar);
        if (placeAdapter != null) {
            refreshSavedData();
            fetchFavoritesFromServer(false);
        }
    }

    @Override
    public void onDestroyView() {
        commitPendingUnsave();
        super.onDestroyView();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CATEGORY, selectedCategoryKey);
        outState.putString(STATE_LOCATION, selectedLocation);
        outState.putString(STATE_QUERY, searchQuery);
    }

    private void fetchFavoritesFromServer(boolean wasShowingSkeleton) {
        SavedRepository.getInstance().fetchFavorites(requireContext(), (savedPlaces, fromNetwork) -> {
            if (!isAdded()) {
                return;
            }
            if (fromNetwork || wasShowingSkeleton) {
                refreshSavedData();
            }
            if (wasShowingSkeleton) {
                SkeletonHelper.hideSkeleton(skeletonSaved, contentSaved, true);
            }
        });
    }

    private void refreshSavedData() {
        SavedRepository repository = SavedRepository.getInstance();

        collections.clear();
        collections.addAll(repository.getCollections());
        if (collectionAdapter != null) {
            collectionAdapter.notifyDataSetChanged();
        }
        if (tvSeeAllCollections != null) {
            tvSeeAllCollections.setText(getString(R.string.saved_see_all_format, collections.size()));
        }

        List<SavedPlace> allSaved = repository.getSavedPlaces();
        int totalCount = allSaved.size();
        int templesCount = 0;
        int beachesCount = 0;
        int activitiesCount = 0;

        for (SavedPlace place : allSaved) {
            String category = place.getFilterCategory();
            if (SavedRepository.CATEGORY_TEMPLES.equalsIgnoreCase(category)) {
                templesCount++;
            } else if (SavedRepository.CATEGORY_BEACHES.equalsIgnoreCase(category)) {
                beachesCount++;
            } else if (SavedRepository.CATEGORY_ACTIVITIES.equalsIgnoreCase(category)) {
                activitiesCount++;
            }
        }

        List<CategoryChip> updatedChips = new ArrayList<>();
        updatedChips.add(new CategoryChip(
                SavedRepository.CATEGORY_ALL,
                String.format(Locale.US, getString(R.string.category_all_count), totalCount),
                0,
                false
        ));
        updatedChips.add(new CategoryChip(
                SavedRepository.CATEGORY_TEMPLES,
                String.format(Locale.US, getString(R.string.category_temples_count), templesCount),
                0,
                false
        ));
        updatedChips.add(new CategoryChip(
                SavedRepository.CATEGORY_BEACHES,
                String.format(Locale.US, getString(R.string.category_beaches_count), beachesCount),
                0,
                false
        ));
        updatedChips.add(new CategoryChip(
                SavedRepository.CATEGORY_ACTIVITIES,
                String.format(Locale.US, getString(R.string.category_activities_count), activitiesCount),
                0,
                false
        ));

        if (chipAdapter != null) {
            chipAdapter.updateChips(updatedChips, selectedCategoryKey);
        }
        applyCategoryFilter();
    }

    private void applyCategoryFilter() {
        filteredPlaces.clear();
        String queryLower = searchQuery.toLowerCase(Locale.US);
        String cleanProvince = selectedLocation.replace(", Cambodia", "").trim().toLowerCase(Locale.US);

        for (SavedPlace place : SavedRepository.getInstance().getSavedPlaces()) {
            boolean matchesCategory = SavedRepository.CATEGORY_ALL.equals(selectedCategoryKey)
                    || place.getFilterCategory().equalsIgnoreCase(selectedCategoryKey);
            boolean matchesProvince = ALL_CAMBODIA.equals(selectedLocation)
                    || (place.getLocation() != null && place.getLocation().toLowerCase(Locale.US).contains(cleanProvince));
            boolean matchesQuery = queryLower.isEmpty()
                    || place.getTitle().toLowerCase(Locale.US).contains(queryLower)
                    || place.getLocation().toLowerCase(Locale.US).contains(queryLower)
                    || place.getBadgeLabel().toLowerCase(Locale.US).contains(queryLower)
                    || place.getTagLabel().toLowerCase(Locale.US).contains(queryLower)
                    || place.getFilterCategory().toLowerCase(Locale.US).contains(queryLower);
            if (matchesCategory && matchesProvince && matchesQuery) {
                filteredPlaces.add(place);
            }
        }
        if (placeAdapter != null) {
            placeAdapter.notifyDataSetChanged();
        }

        boolean isEmpty = filteredPlaces.isEmpty();
        if (rvSavedPlaces != null) {
            rvSavedPlaces.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
        if (layoutEmptyState != null) {
            layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        }
        if (isEmpty && tvEmptyTitle != null && tvEmptySubtitle != null) {
            boolean hasQuery = !queryLower.isEmpty();
            tvEmptyTitle.setText(hasQuery ? R.string.saved_search_empty_title : R.string.saved_empty_title);
            tvEmptySubtitle.setText(hasQuery ? R.string.saved_search_empty_subtitle : R.string.saved_empty_subtitle);
        }
    }

    private void showCreateCollectionDialog() {
        ModernDialog.showCreateCollectionSheet(requireContext(), (title, subtitle) -> {
            SavedRepository.getInstance().addCollection(title, subtitle);
            refreshSavedData();
            ActionMessage.showSuccess(this, "Collection Created", "Created \"" + title + "\"");
        });
    }

    private void showAllCollectionsDialog() {
        List<SavedCollection> all = SavedRepository.getInstance().getCollections();
        String[] titles = new String[all.size()];
        String[] subtitles = new String[all.size()];
        for (int i = 0; i < all.size(); i++) {
            SavedCollection c = all.get(i);
            titles[i] = c.getTitle();
            int spots = c.getSpotCount();
            subtitles[i] = (spots == 1 ? "1 spot" : spots + " spots") + " • " + c.getSubtitle();
        }
        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                "My Collections (" + all.size() + ")",
                "Your curated Cambodia travel lists",
                titles,
                subtitles,
                0,
                index -> {
                    SavedCollection chosen = all.get(index);
                    ActionMessage.showInfo(this, chosen.getTitle() + " • " + chosen.getSubtitle());
                }
        );
    }

    private void showLocationPicker() {
        List<ProvinceDto> provinces = DestinationRepository.getInstance().getProvinces();
        List<String> titlesList = new ArrayList<>();
        List<String> subtitlesList = new ArrayList<>();
        titlesList.add(ALL_CAMBODIA);
        subtitlesList.add("Show all saved places across Cambodia");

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
                "Filter saved places by province",
                locations,
                subtitles,
                selectedIndex,
                index -> {
                    selectedLocation = locations[index];
                    if (tvLocation != null) {
                        tvLocation.setText(selectedLocation);
                    }
                    applyCategoryFilter();
                }
        );
    }

    private void openNotifications() {
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(
                            R.anim.anim_sheet_enter,
                            R.anim.anim_sheet_exit,
                            R.anim.anim_sheet_enter,
                            R.anim.anim_sheet_exit
                    )
                    .replace(R.id.navHostFragment, new NotificationsFragment())
                    .addToBackStack(null)
                    .commit();
        }
    }

    private void openDestinationDetail(SavedPlace place) {
        if (getActivity() != null && place != null) {
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(
                            R.anim.anim_sheet_enter,
                            R.anim.anim_sheet_exit,
                            R.anim.anim_sheet_enter,
                            R.anim.anim_sheet_exit
                    )
                    .replace(
                            R.id.navHostFragment,
                            TravellerDestinationDetailFragment.newInstance(place.toDestination()),
                            "DETAIL"
                    )
                    .addToBackStack(null)
                    .commit();
        }
    }
}
