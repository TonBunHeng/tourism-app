package com.example.smarttourismapp.ui.traveller;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.ui.adapters.CategoryAdapter;
import com.example.smarttourismapp.ui.adapters.DestinationAdapter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.example.smarttourismapp.ui.notifications.NotificationsFragment;

public class TravellerHomeFragment extends Fragment {

    private final List<Destination> allDestinations = new ArrayList<>();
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
        View locationRow = view.findViewById(R.id.locationRow);
        View btnViewMapSpots = view.findViewById(R.id.btnViewMapSpots);
        View cardExploreMap = view.findViewById(R.id.cardExploreMap);
        RecyclerView rvCategories = view.findViewById(R.id.rvCategories);
        RecyclerView rvDestinations = view.findViewById(R.id.rvDestinations);

        seedDestinations();

        // Setup Category Chips
        List<CategoryChip> categories = Arrays.asList(
                new CategoryChip("All", "All (5)", 0, false),
                new CategoryChip("Historical", "Historical", R.color.traveller_dot_historical, true),
                new CategoryChip("Nature", "Nature", R.color.traveller_dot_nature, true),
                new CategoryChip("Culture", "Culture", R.color.traveller_dot_culture, true),
                new CategoryChip("Beaches", "Beaches", R.color.traveller_dot_beaches, true)
        );
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        CategoryAdapter categoryAdapter = new CategoryAdapter(categories, selectedCategoryKey, category -> {
            selectedCategoryKey = category.getKey();
            applyFilters();
        });
        rvCategories.setAdapter(categoryAdapter);

        // Setup Destinations List / Grid
        rvDestinations.setLayoutManager(new LinearLayoutManager(requireContext()));
        destinationAdapter = new DestinationAdapter(filteredDestinations, new DestinationAdapter.OnDestinationActionListener() {
            @Override
            public void onDestinationClicked(Destination destination) {
                showToast("Opening " + destination.getTitle());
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

        // Default to List mode (first screenshot) and allow toggling to Grid mode (second screenshot)
        updateViewModeToggle(false);
        btnGridView.setOnClickListener(v -> updateViewModeToggle(true));
        btnListView.setOnClickListener(v -> updateViewModeToggle(false));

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

        // Header & Map interactions
        locationRow.setOnClickListener(v -> showToast("Current location: Siem Reap, Cambodia"));
        btnNotification.setOnClickListener(v -> openNotifications());
        btnFilter.setOnClickListener(v -> showToast("Filter options"));
        View.OnClickListener mapClick = v -> showToast("Opening 34 spots on interactive map");
        btnViewMapSpots.setOnClickListener(mapClick);
        cardExploreMap.setOnClickListener(mapClick);

        applyFilters();
    }

    private void updateViewModeToggle(boolean gridMode) {
        destinationAdapter.setGridMode(gridMode);
        if (gridMode) {
            btnGridView.setBackgroundResource(R.drawable.bg_toggle_active);
            btnListView.setBackground(null);
            btnGridView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_dark));
            btnListView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_hint));
        } else {
            btnListView.setBackgroundResource(R.drawable.bg_toggle_active);
            btnGridView.setBackground(null);
            btnListView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_dark));
            btnGridView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.traveller_text_hint));
        }
    }

    private void applyFilters() {
        filteredDestinations.clear();
        String queryLower = searchQuery.toLowerCase(Locale.US);

        for (Destination destination : allDestinations) {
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

    private void seedDestinations() {
        allDestinations.clear();
        allDestinations.add(new Destination(
                "koh_rong",
                "Koh Rong Island",
                "Preah Sihanouk Province",
                "Beaches",
                4.8,
                "2.5k",
                "45m Catamaran",
                "45m Fast Catamaran",
                Arrays.asList("White Sand", "Crystal Water"),
                "Bioluminescent",
                45,
                R.drawable.img_koh_rong,
                false
        ));
        allDestinations.add(new Destination(
                "angkor_wat",
                "Angkor Wat Heritage",
                "Siem Reap Province",
                "Historical",
                4.9,
                "8.1k",
                "15m Tuk-Tuk",
                "15m Tuk-Tuk Ride",
                Arrays.asList("UNESCO", "Sunrise Tour"),
                "Historical",
                35,
                R.drawable.img_angkor_wat,
                false
        ));
        allDestinations.add(new Destination(
                "kampot_bokor",
                "Kampot & Bokor Park",
                "Kampot Province",
                "Nature",
                4.7,
                "1.4k",
                "30m Riverside",
                "30m Mountain Drive",
                Arrays.asList("Pepper Farm", "Waterfall"),
                "Nature",
                28,
                R.drawable.img_kampot,
                false
        ));
        allDestinations.add(new Destination(
                "royal_palace",
                "Royal Palace Heritage",
                "Phnom Penh",
                "Culture",
                4.6,
                "3.2k",
                "10m Cyclo",
                "10m City Cyclo",
                Arrays.asList("Silver Pagoda", "Riverfront"),
                "Culture",
                22,
                R.drawable.img_phnom_penh,
                false
        ));
    }

    private void openNotifications() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.navHostFragment, NotificationsFragment.newInstance(), "NOTIFICATIONS")
                .addToBackStack("NOTIFICATIONS")
                .commit();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
