package com.example.smarttourismapp.data.repository;

import android.content.Context;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.FavoriteDto;
import com.example.smarttourismapp.data.remote.response.FavoriteToggleData;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.model.SavedCollection;
import com.example.smarttourismapp.model.SavedPlace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class SavedRepository {

    public interface OnFavoritesLoadedListener {
        void onFavoritesLoaded(List<SavedPlace> savedPlaces, boolean fromNetwork);
    }

    public static final String CATEGORY_ALL = "All";
    public static final String CATEGORY_TEMPLES = "Temples";
    public static final String CATEGORY_BEACHES = "Beaches";
    public static final String CATEGORY_ACTIVITIES = "Activities";

    private static volatile SavedRepository instance;

    private final List<SavedCollection> collections = new ArrayList<>();
    private final List<SavedPlace> savedPlaces = new ArrayList<>();
    private final MutableLiveData<List<SavedPlace>> savedPlacesLiveData = new MutableLiveData<>();
    private boolean usingRemoteFavorites = false;

    private SavedRepository() {
        seedCollections();
        seedSavedPlaces();
        savedPlacesLiveData.setValue(getSavedPlaces());
    }

    public static SavedRepository getInstance() {
        if (instance == null) {
            synchronized (SavedRepository.class) {
                if (instance == null) {
                    instance = new SavedRepository();
                }
            }
        }
        return instance;
    }

    public LiveData<List<SavedPlace>> getSavedPlacesLiveData() {
        return savedPlacesLiveData;
    }

    public List<SavedCollection> getCollections() {
        updateCollectionImages();
        return Collections.unmodifiableList(collections);
    }

    public boolean hasLoadedFavoritesFromNetwork() {
        return usingRemoteFavorites;
    }

    public void addCollection(String title, String subtitle) {
        int index = collections.size() + 1;
        int imageRes = (index % 2 == 0) ? R.drawable.img_angkor_wat : R.drawable.img_kampot;
        String databaseImageUrl = null;
        for (SavedPlace place : getSavedPlaces()) {
            if (place.getImageUrl() != null && !place.getImageUrl().isEmpty()) {
                databaseImageUrl = place.getImageUrl();
                break;
            }
        }
        collections.add(0, new SavedCollection(
                "collection_" + index,
                title,
                subtitle,
                0,
                imageRes,
                databaseImageUrl
        ));
    }

    public void fetchFavorites(@NonNull Context context, @Nullable OnFavoritesLoadedListener listener) {
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            if (listener != null) {
                listener.onFavoritesLoaded(getSavedPlaces(), false);
            }
            return;
        }

        ApiClient.getApiService().getFavorites().enqueue(new Callback<ApiResponse<List<FavoriteDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<FavoriteDto>>> call,
                    @NonNull Response<ApiResponse<List<FavoriteDto>>> response
            ) {
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().isSuccess()
                        && response.body().getData() != null) {

                    List<SavedPlace> remoteSaved = new ArrayList<>();
                    Set<Long> remoteIds = new HashSet<>();

                    for (FavoriteDto fav : response.body().getData()) {
                        PlaceDto place = fav.getPlace();
                        if (place == null) {
                            continue;
                        }
                        remoteIds.add(place.getId());
                        remoteSaved.add(mapFavoriteDto(fav, place));
                    }

                    savedPlaces.clear();
                    savedPlaces.addAll(remoteSaved);
                    usingRemoteFavorites = true;
                    DestinationRepository.getInstance().markBookmarkedRemoteIds(remoteIds);
                    savedPlacesLiveData.postValue(getSavedPlaces());

                    if (listener != null) {
                        listener.onFavoritesLoaded(getSavedPlaces(), true);
                    }
                } else if (response.code() == 401) {
                    clearSessionFavorites();
                    if (listener != null) {
                        listener.onFavoritesLoaded(getSavedPlaces(), true);
                    }
                } else if (listener != null) {
                    listener.onFavoritesLoaded(getSavedPlaces(), false);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<FavoriteDto>>> call, @NonNull Throwable t) {
                if (listener != null) {
                    listener.onFavoritesLoaded(getSavedPlaces(), false);
                }
            }
        });
    }

    public synchronized void clearSessionFavorites() {
        savedPlaces.clear();
        usingRemoteFavorites = false;
        DestinationRepository.getInstance().markBookmarkedRemoteIds(Collections.emptySet());
        savedPlacesLiveData.postValue(Collections.emptyList());
    }

    public List<SavedPlace> getSavedPlaces() {
        syncFromDestinationRepository();
        List<SavedPlace> active = new ArrayList<>();
        for (SavedPlace place : savedPlaces) {
            if (place.isSaved()) {
                active.add(place);
            }
        }
        return active;
    }

    public void toggleSaved(@NonNull Context context, @NonNull SavedPlace place) {
        boolean nextState = !place.isSaved();
        place.setSaved(nextState);
        for (Destination dest : DestinationRepository.getInstance().getDestinations()) {
            if (dest.getId().equals(place.getDestinationId())) {
                dest.setBookmarked(nextState);
                break;
            }
        }

        long remoteId = parseRemoteId(place.getDestinationId());
        if (remoteId > 0 && SessionManager.getInstance(context).isLoggedIn()) {
            ApiClient.getApiService().toggleFavorite(remoteId)
                    .enqueue(new Callback<ApiResponse<FavoriteToggleData>>() {
                        @Override
                        public void onResponse(
                                @NonNull Call<ApiResponse<FavoriteToggleData>> call,
                                @NonNull Response<ApiResponse<FavoriteToggleData>> response
                        ) {
                            if (response.isSuccessful()
                                    && response.body() != null
                                    && response.body().isSuccess()
                                    && response.body().getData() != null) {
                                boolean serverState = response.body().getData().isFavorite();
                                place.setSaved(serverState);
                                Destination dest = DestinationRepository.getInstance()
                                        .getDestinationById(place.getDestinationId());
                                if (dest != null) {
                                    dest.setBookmarked(serverState);
                                }
                                savedPlacesLiveData.postValue(getSavedPlaces());
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ApiResponse<FavoriteToggleData>> call, @NonNull Throwable t) {
                            // Keep optimistic state
                        }
                    });
        } else {
            savedPlacesLiveData.postValue(getSavedPlaces());
        }
    }

    public void setSavedByDestinationId(String destinationId, boolean saved) {
        SavedPlace existing = findByDestinationId(destinationId);
        if (existing != null) {
            existing.setSaved(saved);
        } else if (saved) {
            Destination dest = DestinationRepository.getInstance().getDestinationById(destinationId);
            if (dest != null) {
                savedPlaces.add(0, toSavedPlace(dest));
            }
        }
        savedPlacesLiveData.postValue(getSavedPlaces());
    }

    public void syncFromDestinationRepository() {
        for (Destination dest : DestinationRepository.getInstance().getDestinations()) {
            SavedPlace existing = findByDestinationId(dest.getId());
            if (existing != null) {
                if (usingRemoteFavorites) {
                    existing.setSaved(dest.isBookmarked());
                } else if (dest.isBookmarked() && !existing.isSaved()) {
                    existing.setSaved(true);
                }
            } else if (dest.isBookmarked()) {
                savedPlaces.add(0, toSavedPlace(dest));
            }
        }
    }

    public void syncAfterPlacesLoaded() {
        List<Destination> liveDestinations = DestinationRepository.getInstance().getDestinations();
        if (usingRemoteFavorites) {
            if (liveDestinations.isEmpty() && !savedPlaces.isEmpty()) {
                savedPlaces.clear();
                savedPlacesLiveData.postValue(Collections.emptyList());
            }
            return;
        }
        Set<String> validIds = new HashSet<>();
        for (Destination dest : liveDestinations) {
            validIds.add(dest.getId());
        }
        boolean removed = savedPlaces.removeIf(place -> !validIds.contains(place.getDestinationId()));
        syncFromDestinationRepository();
        if (removed) {
            savedPlacesLiveData.postValue(getSavedPlaces());
        }
    }

    private SavedPlace toSavedPlace(Destination dest) {
        String rawCat = dest.getRawCategoryName() != null ? dest.getRawCategoryName() : dest.getCategory();
        String filterCategory = mapDestinationCategory(rawCat);
        String badge = rawCat.toUpperCase(Locale.US);
        String tag = (dest.getHighlightTag() != null && !dest.getHighlightTag().isEmpty())
                ? dest.getHighlightTag()
                : rawCat;
        return new SavedPlace(
                "saved_" + dest.getId(),
                dest.getId(),
                dest.getTitle(),
                dest.getProvince(),
                badge,
                filterCategory,
                tag,
                dest.getRating(),
                dest.getReviewCount(),
                dest.getPricePerDay(),
                dest.getPricePerDay() > 0 ? "/ day" : "Free Entry",
                dest.getImageResId(),
                dest.getImageUrl(),
                true
        );
    }

    private SavedPlace mapFavoriteDto(FavoriteDto fav, PlaceDto place) {
        String rawCategory = place.getCategoryName() != null && !place.getCategoryName().isEmpty()
                ? place.getCategoryName()
                : "Place";
        String province = place.getProvinceName() != null && !place.getProvinceName().isEmpty()
                ? place.getProvinceName()
                : "Cambodia";
        String filterCategory = mapDestinationCategory(rawCategory);
        int price = parsePrice(place.getPrice());
        String priceUnit = price > 0 ? "/ day" : "Free Entry";
        String reviews = formatReviewCount(place.getReviewsCount());

        SavedPlace saved = new SavedPlace(
                "fav_" + fav.getId(),
                String.valueOf(place.getId()),
                place.getName(),
                province,
                rawCategory.toUpperCase(Locale.US),
                filterCategory,
                rawCategory,
                place.getRating() > 0 ? place.getRating() : 4.7,
                reviews,
                price,
                priceUnit,
                resolveFallbackImage(filterCategory, province),
                place.getImageUrl(),
                true
        );
        saved.setFavoriteId(fav.getId());
        saved.setVisited(fav.isVisited());
        return saved;
    }

    private SavedPlace findByDestinationId(String destinationId) {
        for (SavedPlace place : savedPlaces) {
            if (place.getDestinationId().equals(destinationId)) {
                return place;
            }
        }
        return null;
    }

    private String mapDestinationCategory(String category) {
        String lower = category != null ? category.toLowerCase(Locale.US) : "";
        if (lower.contains("beach") || lower.contains("island")) {
            return CATEGORY_BEACHES;
        }
        if (lower.contains("temple") || lower.contains("historical")
                || lower.contains("palace") || lower.contains("culture")
                || lower.contains("cultural") || lower.contains("museum")) {
            return CATEGORY_TEMPLES;
        }
        return CATEGORY_ACTIVITIES;
    }

    @DrawableRes
    private int resolveFallbackImage(String filterCategory, String province) {
        String provLower = province != null ? province.toLowerCase(Locale.US) : "";
        if (CATEGORY_BEACHES.equals(filterCategory) || provLower.contains("sihanouk")) {
            return R.drawable.img_koh_rong;
        }
        if (CATEGORY_ACTIVITIES.equals(filterCategory) || provLower.contains("kampot")) {
            return R.drawable.img_kampot;
        }
        if (provLower.contains("phnom penh")) {
            return R.drawable.img_phnom_penh;
        }
        return R.drawable.img_angkor_wat;
    }

    private int parsePrice(String rawPrice) {
        if (rawPrice == null || rawPrice.isEmpty() || rawPrice.toLowerCase(Locale.US).contains("free")) {
            return 0;
        }
        Matcher matcher = Pattern.compile("\\d+").matcher(rawPrice);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group());
            } catch (NumberFormatException ignored) {
            }
        }
        return 15;
    }

    private String formatReviewCount(int count) {
        if (count >= 1000) {
            return String.format(Locale.US, "%.1fk", count / 1000.0);
        }
        return String.valueOf(Math.max(count, 0));
    }

    private long parseRemoteId(String destinationId) {
        try {
            return Long.parseLong(destinationId);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private void updateCollectionImages() {
        List<SavedPlace> active = getSavedPlaces();
        for (int i = 0; i < collections.size(); i++) {
            SavedCollection c = collections.get(i);
            String bestImageUrl = null;
            int count = 0;

            for (SavedPlace place : active) {
                boolean matches = false;
                if ("island_escapes".equals(c.getId())) {
                    matches = CATEGORY_BEACHES.equalsIgnoreCase(place.getFilterCategory())
                            || (place.getLocation() != null && place.getLocation().toLowerCase(Locale.US).contains("sihanouk"));
                } else if ("temple_heritage".equals(c.getId())) {
                    matches = CATEGORY_TEMPLES.equalsIgnoreCase(place.getFilterCategory())
                            || (place.getLocation() != null && place.getLocation().toLowerCase(Locale.US).contains("siem reap"));
                } else {
                    matches = true;
                }

                if (matches) {
                    count++;
                    if (bestImageUrl == null && place.getImageUrl() != null && !place.getImageUrl().isEmpty()) {
                        bestImageUrl = place.getImageUrl();
                    }
                }
            }

            if (bestImageUrl == null) {
                for (SavedPlace place : active) {
                    if (place.getImageUrl() != null && !place.getImageUrl().isEmpty()) {
                        bestImageUrl = place.getImageUrl();
                        break;
                    }
                }
            }

            int finalCount = (usingRemoteFavorites || DestinationRepository.getInstance().hasLoadedPlacesFromNetwork())
                    ? count
                    : (count > 0 ? count : c.getSpotCount());
            String finalImageUrl = bestImageUrl != null ? bestImageUrl : c.getImageUrl();

            collections.set(i, new SavedCollection(
                    c.getId(),
                    c.getTitle(),
                    c.getSubtitle(),
                    finalCount,
                    c.getImageResId(),
                    finalImageUrl
            ));
        }
    }

    private void seedCollections() {
        collections.clear();
        collections.add(new SavedCollection(
                "island_escapes",
                "Island Escapes",
                "Koh Rong & Sanloem",
                4,
                R.drawable.img_koh_rong
        ));
        collections.add(new SavedCollection(
                "temple_heritage",
                "Temple Heritage",
                "Angkor & Siem Reap",
                5,
                R.drawable.img_angkor_wat
        ));
    }

    private void seedSavedPlaces() {
        savedPlaces.clear();
        savedPlaces.add(new SavedPlace(
                "saved_koh_rong_sanloem",
                "koh_rong",
                "Koh Rong Sanloem Island",
                "Preah Sihanouk Province",
                "BEACHFRONT",
                CATEGORY_BEACHES,
                "Beach",
                4.8,
                "2.5k",
                45,
                "/ night",
                R.drawable.img_koh_rong,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_royal_palace",
                "royal_palace",
                "Royal Palace & Silver Pagoda",
                "Phnom Penh, Riverfront",
                "PALACE",
                CATEGORY_TEMPLES,
                "Cultural",
                4.7,
                "1.9k",
                40,
                "/ entry",
                R.drawable.img_phnom_penh,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_angkor_wat",
                "angkor_wat",
                "Angkor Wat Heritage",
                "Siem Reap Province",
                "TEMPLE",
                CATEGORY_TEMPLES,
                "UNESCO",
                4.9,
                "8.1k",
                37,
                "/ entry",
                R.drawable.img_angkor_wat,
                true
        ));
    }
}
