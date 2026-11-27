package com.example.smarttourismapp.ui.traveller;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.SavedCollection;
import com.example.smarttourismapp.model.SavedPlace;
import com.example.smarttourismapp.ui.adapters.SavedCollectionAdapter;
import com.example.smarttourismapp.ui.adapters.SavedFilterChipAdapter;
import com.example.smarttourismapp.ui.adapters.SavedPlaceAdapter;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.KeyboardUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TravellerSavedFragment extends Fragment {

    private static final String STATE_CATEGORY = "state_saved_category";
    private static final String STATE_LOCATION = "state_saved_location";
    private static final String STATE_QUERY = "state_saved_query";

    private final List<SavedCollection> collections = new ArrayList<>();
    private final List<CategoryChip> categoryChips = new ArrayList<>();
    private final List<SavedPlace> filteredPlaces = new ArrayList<>();

    private SavedCollectionAdapter collectionAdapter;
    private SavedFilterChipAdapter chipAdapter;
    private SavedPlaceAdapter placeAdapter;

    private TextView tvLocation;
    private TextView tvSeeAllCollections;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private RecyclerView rvSavedPlaces;
    private View layoutEmptyState;
    private TextView tvEmptyTitle;
    private TextView tvEmptySubtitle;

    private String selectedCategoryKey = SavedRepository.CATEGORY_ALL;
    private String selectedLocation;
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

        selectedLocation = getString(R.string.traveller_location);
        if (savedInstanceState != null) {
            selectedCategoryKey = savedInstanceState.getString(STATE_CATEGORY, SavedRepository.CATEGORY_ALL);
            selectedLocation = savedInstanceState.getString(STATE_LOCATION, selectedLocation);
            searchQuery = savedInstanceState.getString(STATE_QUERY, "");
        }

        tvLocation = view.findViewById(R.id.tvLocation);
        tvSeeAllCollections = view.findViewById(R.id.tvSeeAllCollections);
        etSearch = view.findViewById(R.id.etSearch);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        rvSavedPlaces = view.findViewById(R.id.rvSavedPlaces);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = view.findViewById(R.id.tvEmptySubtitle);

        NestedScrollView nestedScrollView = view.findViewById(R.id.nestedScrollView);
        KeyboardUtils.setupFormKeyboardAvoidance(nestedScrollView);

        View locationRow = view.findViewById(R.id.locationRow);
        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View cardAvatar = view.findViewById(R.id.cardAvatar);
        TextView btnNewCollection = view.findViewById(R.id.btnNewCollection);
        View btnExploreEmpty = view.findViewById(R.id.btnExploreEmpty);
        RecyclerView rvCollections = view.findViewById(R.id.rvCollections);
        RecyclerView rvSavedCategories = view.findViewById(R.id.rvSavedCategories);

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

        // Listen for bookmark updates from Destination Detail
        getParentFragmentManager().setFragmentResultListener(
                TravellerDestinationDetailFragment.RESULT_BOOKMARK_KEY,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> refreshSavedData()
        );

        // Collections carousel
        rvCollections.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        new PagerSnapHelper().attachToRecyclerView(rvCollections);
        collectionAdapter = new SavedCollectionAdapter(collections, collection ->
                showToast(collection.getTitle() + " • " + collection.getSpotCount() + " spots")
        );
        rvCollections.setAdapter(collectionAdapter);

        // Category filter chips
        rvSavedCategories.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        chipAdapter = new SavedFilterChipAdapter(categoryChips, selectedCategoryKey, chip -> {
            selectedCategoryKey = chip.getKey();
            applyCategoryFilter();
        });
        rvSavedCategories.setAdapter(chipAdapter);

        // Saved places list
        rvSavedPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        placeAdapter = new SavedPlaceAdapter(filteredPlaces, new SavedPlaceAdapter.OnSavedPlaceListener() {
            @Override
            public void onPlaceClicked(SavedPlace place) {
                openDestinationDetail(place);
            }

            @Override
            public void onHeartToggled(SavedPlace place, int position) {
                SavedRepository.getInstance().toggleSaved(place);
                showToast("Removed " + place.getTitle() + " from saved");
                refreshSavedData();
            }
        });
        rvSavedPlaces.setAdapter(placeAdapter);

        // Header & action clicks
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

        refreshSavedData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (placeAdapter != null) {
            refreshSavedData();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CATEGORY, selectedCategoryKey);
        outState.putString(STATE_LOCATION, selectedLocation);
        outState.putString(STATE_QUERY, searchQuery);
    }

    private void refreshSavedData() {
        SavedRepository repository = SavedRepository.getInstance();

        collections.clear();
        collections.addAll(repository.getCollections());
        collectionAdapter.notifyDataSetChanged();
        tvSeeAllCollections.setText(getString(R.string.saved_see_all_format, collections.size()));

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
                String.format(Locale.US, "All (%d)", totalCount),
                0,
                false
        ));
        updatedChips.add(new CategoryChip(
                SavedRepository.CATEGORY_TEMPLES,
                String.format(Locale.US, "\uD83C\uDFDB\uFE0F Temples (%d)", templesCount),
                0,
                false
        ));
        updatedChips.add(new CategoryChip(
                SavedRepository.CATEGORY_BEACHES,
                String.format(Locale.US, "\uD83C\uDFDD\uFE0F Beaches (%d)", beachesCount),
                0,
                false
        ));
        updatedChips.add(new CategoryChip(
                SavedRepository.CATEGORY_ACTIVITIES,
                String.format(Locale.US, "\uD83D\uDEF6 Activities (%d)", activitiesCount),
                0,
                false
        ));

        chipAdapter.updateChips(updatedChips, selectedCategoryKey);
        applyCategoryFilter();
    }

    private void applyCategoryFilter() {
        filteredPlaces.clear();
        String queryLower = searchQuery.toLowerCase(Locale.US);
        for (SavedPlace place : SavedRepository.getInstance().getSavedPlaces()) {
            boolean matchesCategory = SavedRepository.CATEGORY_ALL.equals(selectedCategoryKey)
                    || place.getFilterCategory().equalsIgnoreCase(selectedCategoryKey);
            boolean matchesQuery = queryLower.isEmpty()
                    || place.getTitle().toLowerCase(Locale.US).contains(queryLower)
                    || place.getLocation().toLowerCase(Locale.US).contains(queryLower)
                    || place.getBadgeLabel().toLowerCase(Locale.US).contains(queryLower)
                    || place.getTagLabel().toLowerCase(Locale.US).contains(queryLower)
                    || place.getFilterCategory().toLowerCase(Locale.US).contains(queryLower);
            if (matchesCategory && matchesQuery) {
                filteredPlaces.add(place);
            }
        }
        placeAdapter.notifyDataSetChanged();

        boolean isEmpty = filteredPlaces.isEmpty();
        rvSavedPlaces.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if (isEmpty) {
            boolean hasQuery = !queryLower.isEmpty();
            tvEmptyTitle.setText(hasQuery ? R.string.saved_search_empty_title : R.string.saved_empty_title);
            tvEmptySubtitle.setText(hasQuery ? R.string.saved_search_empty_subtitle : R.string.saved_empty_subtitle);
        }
    }

    private void showCreateCollectionDialog() {
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        int topGap = Math.round(12 * getResources().getDisplayMetrics().density);

        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, topGap, pad, 0);

        EditText etName = new EditText(requireContext());
        etName.setHint(R.string.saved_new_name_hint);
        etName.setSingleLine(true);
        container.addView(etName);

        EditText etSubtitle = new EditText(requireContext());
        etSubtitle.setHint(R.string.saved_new_subtitle_hint);
        etSubtitle.setSingleLine(true);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        subParams.topMargin = topGap;
        etSubtitle.setLayoutParams(subParams);
        container.addView(etSubtitle);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.saved_new_dialog_title)
                .setView(container)
                .setNegativeButton(R.string.saved_cancel_action, null)
                .setPositiveButton(R.string.saved_create_action, (dialog, which) -> {
                    String title = etName.getText() == null ? "" : etName.getText().toString().trim();
                    String subtitle = etSubtitle.getText() == null ? "" : etSubtitle.getText().toString().trim();
                    if (TextUtils.isEmpty(title)) {
                        showToast("Please enter a collection name");
                        return;
                    }
                    if (TextUtils.isEmpty(subtitle)) {
                        subtitle = "Cambodia Favorites";
                    }
                    SavedRepository.getInstance().addCollection(title, subtitle);
                    refreshSavedData();
                    showToast("Created \"" + title + "\"");
                })
                .show();
    }

    private void showAllCollectionsDialog() {
        List<SavedCollection> all = SavedRepository.getInstance().getCollections();
        String[] labels = new String[all.size()];
        for (int i = 0; i < all.size(); i++) {
            SavedCollection c = all.get(i);
            labels[i] = c.getTitle() + " (" + c.getSpotCount() + " spots) — " + c.getSubtitle();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("My Collections (" + all.size() + ")")
                .setItems(labels, (dialog, which) -> {
                    SavedCollection chosen = all.get(which);
                    showToast(chosen.getTitle() + " • " + chosen.getSubtitle());
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showLocationPicker() {
        final String[] locations = new String[]{
                "Siem Reap, Cambodia",
                "Phnom Penh, Cambodia",
                "Preah Sihanouk, Cambodia",
                "Kampot, Cambodia"
        };
        new AlertDialog.Builder(requireContext())
                .setTitle("Select Location")
                .setItems(locations, (dialog, which) -> {
                    selectedLocation = locations[which];
                    tvLocation.setText(selectedLocation);
                })
                .show();
    }

    private void openNotifications() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.navHostFragment, NotificationsFragment.newInstance(), "NOTIFICATIONS")
                .addToBackStack("NOTIFICATIONS")
                .commit();
    }

    private void openDestinationDetail(SavedPlace place) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.navHostFragment,
                        TravellerDestinationDetailFragment.newInstance(place.toDestination()),
                        "DETAIL"
                )
                .addToBackStack("DETAIL")
                .commit();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
