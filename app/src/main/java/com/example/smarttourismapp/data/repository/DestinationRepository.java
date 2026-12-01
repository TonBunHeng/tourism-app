package com.example.smarttourismapp.data.repository;

import android.content.Context;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.local.preferences.TravelDataCache;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.CategoryDto;
import com.example.smarttourismapp.data.remote.response.FavoriteToggleData;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.data.remote.response.SyncPulseResponse;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.Destination;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Shared repository for Cambodia destinations backed by Laravel REST API + Pagination
 * (/travel/places, /travel/categories, /travel/provinces) with persistent local caching
 * to speed up rendering and save mobile data for travellers on roaming / tourist SIMs.
 */
public final class DestinationRepository {

    public static final int DEFAULT_PAGE_SIZE = 12;
    private static final long QUERY_CACHE_TTL_MS = 5 * 60 * 1000L; // 5 minutes
    private static final long PULSE_CHECK_MIN_INTERVAL_MS = 20_000L;
    private static final int MAX_QUERY_CACHE_ENTRIES = 20;

    public enum FeedStatus {
        UPDATING,
        NEW_FEED_AVAILABLE,
        UPDATED,
        CACHED,
        OFFLINE_CACHED,
        ERROR
    }

    public static final class FeedState {
        private final FeedStatus status;
        private final long lastUpdatedAtMs;
        private final int newCountHint;

        public FeedState(@NonNull FeedStatus status, long lastUpdatedAtMs, int newCountHint) {
            this.status = status;
            this.lastUpdatedAtMs = lastUpdatedAtMs;
            this.newCountHint = Math.max(0, newCountHint);
        }

        @NonNull
        public FeedStatus getStatus() {
            return status;
        }

        public long getLastUpdatedAtMs() {
            return lastUpdatedAtMs;
        }

        public int getNewCountHint() {
            return newCountHint;
        }
    }

    public interface OnPlacesLoadedListener {
        void onPlacesLoaded(List<Destination> destinations, boolean fromNetwork);
    }

    public interface OnPlacesPageListener {
        void onPlacesPageLoaded(List<Destination> destinations, boolean fromNetwork, boolean hasMore);
    }

    public interface OnFilteredPlacesListener {
        void onFilteredPlacesLoaded(
                List<Destination> items,
                int currentPage,
                int lastPage,
                int total,
                boolean fromNetwork,
                boolean hasMore
        );
    }

    public interface OnCategoriesLoadedListener {
        void onCategoriesLoaded(List<CategoryChip> categories, boolean fromNetwork);
    }

    public interface OnProvincesLoadedListener {
        void onProvincesLoaded(List<ProvinceDto> provinces, boolean fromNetwork);
    }

    private static final class CachedQueryEntry {
        final List<Destination> items = new ArrayList<>();
        int currentPage;
        int lastPage;
        int total;
        long cachedAtMs;
    }

    private static volatile DestinationRepository instance;

    private TravelDataCache dataCache;
    private final List<Destination> destinations = new ArrayList<>();
    private final List<PlaceDto> cachedPlaceDtos = new ArrayList<>();
    private final List<CategoryChip> cachedCategories = new ArrayList<>();
    private final List<ProvinceDto> cachedProvinces = new ArrayList<>();
    private final Set<Long> bookmarkedRemoteIds = new HashSet<>();

    private final Map<String, CachedQueryEntry> queryCache =
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, CachedQueryEntry> eldest) {
                    return size() > MAX_QUERY_CACHE_ENTRIES;
                }
            };

    private final MutableLiveData<List<Destination>> destinationsLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<CategoryChip>> categoriesLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<ProvinceDto>> provincesLiveData = new MutableLiveData<>();
    private final MutableLiveData<FeedState> feedStatusLiveData =
            new MutableLiveData<>(new FeedState(FeedStatus.CACHED, 0L, 0));

    private boolean hasLoadedPlacesFromNetwork = false;
    private boolean hasLoadedCategoriesFromNetwork = false;
    private boolean hasLoadedProvincesFromNetwork = false;

    private int currentPage = 0;
    private int lastPage = 1;
    private int totalPlaces = 0;
    private boolean isLoadingFirstPage = false;
    private boolean isLoadingNextPage = false;
    private boolean isCheckingNewFeed = false;
    private boolean hasNewFeedAvailable = false;
    private long lastPulseCheckAtMs = 0L;
    private long lastFeedUpdatedAtMs = 0L;
    private String knownPlacesStamp = null;

    private DestinationRepository() {
        seedDestinations();
        seedDefaultCategories();
        destinationsLiveData.setValue(getDestinations());
        categoriesLiveData.setValue(getCategoryChips());
        provincesLiveData.setValue(getProvinces());
    }

    public static void init(@NonNull Context context) {
        getInstance().attachContext(context);
    }

    public static DestinationRepository getInstance() {
        if (instance == null) {
            synchronized (DestinationRepository.class) {
                if (instance == null) {
                    instance = new DestinationRepository();
                }
            }
        }
        return instance;
    }

    public synchronized void attachContext(@NonNull Context context) {
        if (dataCache != null) {
            return;
        }
        dataCache = TravelDataCache.getInstance(context.getApplicationContext());
        hydrateFromDiskCache();
    }

    private void hydrateFromDiskCache() {
        if (dataCache == null) {
            return;
        }
        TravelDataCache.CachedPlacesSnapshot snapshot = dataCache.loadPlaces();
        knownPlacesStamp = dataCache.getPlacesStamp();
        if (snapshot != null && !snapshot.places.isEmpty()) {
            cachedPlaceDtos.clear();
            cachedPlaceDtos.addAll(snapshot.places);
            destinations.clear();
            for (PlaceDto dto : snapshot.places) {
                boolean bookmarked = bookmarkedRemoteIds.contains(dto.getId());
                destinations.add(mapPlaceDto(dto, bookmarked));
            }
            currentPage = Math.max(snapshot.currentPage, 1);
            lastPage = Math.max(snapshot.lastPage, currentPage);
            totalPlaces = Math.max(snapshot.total, destinations.size());
            lastFeedUpdatedAtMs = snapshot.cachedAtMs;
            hasLoadedPlacesFromNetwork = true;
            destinationsLiveData.postValue(getDestinations());
            feedStatusLiveData.postValue(new FeedState(
                    ApiClient.isNetworkAvailable(null) ? FeedStatus.CACHED : FeedStatus.OFFLINE_CACHED,
                    lastFeedUpdatedAtMs,
                    0
            ));
        }

        List<CategoryDto> diskCategories = dataCache.loadCategories();
        if (!diskCategories.isEmpty()) {
            List<CategoryChip> chips = buildCategoryChips(diskCategories);
            cachedCategories.clear();
            cachedCategories.addAll(chips);
            hasLoadedCategoriesFromNetwork = true;
            categoriesLiveData.postValue(getCategoryChips());
        }

        List<ProvinceDto> diskProvinces = dataCache.loadProvinces();
        if (!diskProvinces.isEmpty()) {
            List<ProvinceDto> sorted = sortProvinces(diskProvinces);
            cachedProvinces.clear();
            cachedProvinces.addAll(sorted);
            hasLoadedProvincesFromNetwork = true;
            provincesLiveData.postValue(getProvinces());
        }
    }

    public List<Destination> getDestinations() {
        return Collections.unmodifiableList(new ArrayList<>(destinations));
    }

    public boolean hasLoadedPlacesFromNetwork() {
        return hasLoadedPlacesFromNetwork;
    }

    public boolean hasLoadedCategoriesFromNetwork() {
        return hasLoadedCategoriesFromNetwork;
    }

    public boolean hasLoadedProvincesFromNetwork() {
        return hasLoadedProvincesFromNetwork;
    }

    public boolean isPlacesCacheFresh() {
        return dataCache != null && dataCache.isPlacesFresh() && !destinations.isEmpty() && currentPage >= 1;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getLastPage() {
        return lastPage;
    }

    public int getTotalPlaces() {
        return totalPlaces > 0 ? totalPlaces : destinations.size();
    }

    public boolean hasMorePages() {
        return currentPage >= 1 && currentPage < lastPage;
    }

    public boolean isLoadingFirstPage() {
        return isLoadingFirstPage;
    }

    public boolean isLoadingNextPage() {
        return isLoadingNextPage;
    }

    public List<CategoryChip> getCategoryChips() {
        return Collections.unmodifiableList(new ArrayList<>(cachedCategories));
    }

    public List<ProvinceDto> getProvinces() {
        return Collections.unmodifiableList(new ArrayList<>(cachedProvinces));
    }

    public LiveData<List<Destination>> getDestinationsLiveData() {
        return destinationsLiveData;
    }

    public LiveData<List<CategoryChip>> getCategoriesLiveData() {
        return categoriesLiveData;
    }

    public LiveData<List<ProvinceDto>> getProvincesLiveData() {
        return provincesLiveData;
    }

    public LiveData<FeedState> getFeedStatusLiveData() {
        return feedStatusLiveData;
    }

    @NonNull
    public FeedState getCurrentFeedState() {
        FeedState state = feedStatusLiveData.getValue();
        return state != null ? state : new FeedState(FeedStatus.CACHED, lastFeedUpdatedAtMs, 0);
    }

    public void onNetworkLost() {
        if (!isLoadingFirstPage && !hasNewFeedAvailable) {
            feedStatusLiveData.postValue(new FeedState(FeedStatus.OFFLINE_CACHED, lastFeedUpdatedAtMs, 0));
        }
    }

    /**
     * Checks lightweight /travel/sync/pulse stamp to detect whether new feed items are available.
     */
    public void checkForNewFeed(boolean force) {
        if (!ApiClient.isNetworkAvailable(null)) {
            onNetworkLost();
            return;
        }
        long now = System.currentTimeMillis();
        if (!force && (isCheckingNewFeed || (now - lastPulseCheckAtMs < PULSE_CHECK_MIN_INTERVAL_MS))) {
            return;
        }
        isCheckingNewFeed = true;
        lastPulseCheckAtMs = now;

        ApiClient.getApiService().getTravelSyncPulse().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<SyncPulseResponse> call,
                    @NonNull Response<SyncPulseResponse> response
            ) {
                isCheckingNewFeed = false;
                if (!response.isSuccessful() || response.body() == null || !response.body().isSuccess()) {
                    return;
                }
                SyncPulseResponse.Stamps stamps = response.body().getStamps();
                String serverPlacesStamp = stamps != null ? stamps.getPlaces() : null;
                if (serverPlacesStamp == null || serverPlacesStamp.isEmpty()) {
                    return;
                }
                if (knownPlacesStamp == null || knownPlacesStamp.isEmpty()) {
                    knownPlacesStamp = serverPlacesStamp;
                    if (dataCache != null) {
                        dataCache.savePlacesStamp(serverPlacesStamp);
                    }
                    return;
                }
                if (!knownPlacesStamp.equals(serverPlacesStamp)) {
                    hasNewFeedAvailable = true;
                    feedStatusLiveData.postValue(new FeedState(
                            FeedStatus.NEW_FEED_AVAILABLE,
                            lastFeedUpdatedAtMs,
                            0
                    ));
                } else {
                    FeedState current = getCurrentFeedState();
                    if (current.getStatus() == FeedStatus.OFFLINE_CACHED
                            || current.getStatus() == FeedStatus.ERROR) {
                        feedStatusLiveData.postValue(new FeedState(
                                hasLoadedPlacesFromNetwork ? FeedStatus.CACHED : FeedStatus.UPDATED,
                                lastFeedUpdatedAtMs,
                                0
                        ));
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<SyncPulseResponse> call, @NonNull Throwable t) {
                isCheckingNewFeed = false;
            }
        });
    }

    private void syncBaselinePlacesStamp() {
        if (!ApiClient.isNetworkAvailable(null)) {
            return;
        }
        ApiClient.getApiService().getTravelSyncPulse().enqueue(new Callback<SyncPulseResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<SyncPulseResponse> call,
                    @NonNull Response<SyncPulseResponse> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    SyncPulseResponse.Stamps stamps = response.body().getStamps();
                    if (stamps != null && stamps.getPlaces() != null && !stamps.getPlaces().isEmpty()) {
                        knownPlacesStamp = stamps.getPlaces();
                        if (dataCache != null) {
                            dataCache.savePlacesStamp(knownPlacesStamp);
                        }
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<SyncPulseResponse> call, @NonNull Throwable t) {
            }
        });
    }

    @Nullable
    public Destination getDestinationById(String id) {
        if (id == null) {
            return null;
        }
        for (Destination dest : destinations) {
            if (id.equals(dest.getId())) {
                return dest;
            }
        }
        for (CachedQueryEntry entry : queryCache.values()) {
            for (Destination dest : entry.items) {
                if (id.equals(dest.getId())) {
                    return dest;
                }
            }
        }
        return null;
    }

    @Nullable
    public PlaceDto getCachedPlaceDetail(long placeId, boolean allowStale) {
        if (dataCache == null) {
            return null;
        }
        return dataCache.loadPlaceDetail(placeId, allowStale);
    }

    public void savePlaceDetail(@Nullable PlaceDto place) {
        if (dataCache != null && place != null) {
            dataCache.savePlaceDetail(place);
        }
    }

    public void markBookmarkedRemoteIds(@NonNull Set<Long> remoteIds) {
        bookmarkedRemoteIds.clear();
        bookmarkedRemoteIds.addAll(remoteIds);
        for (Destination dest : destinations) {
            if (dest.getRemoteId() > 0) {
                dest.setBookmarked(bookmarkedRemoteIds.contains(dest.getRemoteId()));
            }
        }
        for (CachedQueryEntry entry : queryCache.values()) {
            for (Destination dest : entry.items) {
                if (dest.getRemoteId() > 0) {
                    dest.setBookmarked(bookmarkedRemoteIds.contains(dest.getRemoteId()));
                }
            }
        }
        destinationsLiveData.postValue(getDestinations());
    }

    /**
     * Backward-compatible wrapper that fetches page 1 (12 items) with cache awareness.
     */
    public void fetchPlaces(boolean forceRefresh, @Nullable OnPlacesLoadedListener listener) {
        fetchPlacesFirstPage(forceRefresh, (list, fromNetwork, hasMore) -> {
            if (listener != null) {
                listener.onPlacesLoaded(list, fromNetwork);
            }
        });
    }

    /**
     * Fetches page 1 of places (12 items) via REST API, or immediately returns cached data if fresh.
     */
    public void fetchPlacesFirstPage(boolean forceRefresh, @Nullable OnPlacesPageListener listener) {
        if (!forceRefresh && isPlacesCacheFresh()) {
            long cachedAt = dataCache != null ? dataCache.getPlacesCachedAtMs() : lastFeedUpdatedAtMs;
            if (cachedAt > 0) {
                lastFeedUpdatedAtMs = cachedAt;
            }
            if (!hasNewFeedAvailable) {
                feedStatusLiveData.postValue(new FeedState(
                        ApiClient.isNetworkAvailable(null) ? FeedStatus.CACHED : FeedStatus.OFFLINE_CACHED,
                        lastFeedUpdatedAtMs,
                        0
                ));
            }
            checkForNewFeed(false);
            if (listener != null) {
                listener.onPlacesPageLoaded(getDestinations(), false, hasMorePages());
            }
            return;
        }

        if (isLoadingFirstPage) {
            return;
        }
        if (!ApiClient.isNetworkAvailable(null) && !destinations.isEmpty()) {
            feedStatusLiveData.postValue(new FeedState(FeedStatus.OFFLINE_CACHED, lastFeedUpdatedAtMs, 0));
            if (listener != null) {
                listener.onPlacesPageLoaded(getDestinations(), false, hasMorePages());
            }
            return;
        }
        isLoadingFirstPage = true;
        feedStatusLiveData.postValue(new FeedState(FeedStatus.UPDATING, lastFeedUpdatedAtMs, 0));

        final int previousTotal = totalPlaces;
        final String previousFirstId = !destinations.isEmpty() ? destinations.get(0).getId() : null;

        ApiClient.getApiService().getPlaces(1, DEFAULT_PAGE_SIZE, null, null)
                .enqueue(new Callback<ApiResponse<List<PlaceDto>>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<List<PlaceDto>>> call,
                            @NonNull Response<ApiResponse<List<PlaceDto>>> response
                    ) {
                        isLoadingFirstPage = false;
                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isSuccess()
                                && response.body().getData() != null) {

                            Map<String, Boolean> previousBookmarks = collectBookmarks();
                            List<PlaceDto> dtoList = response.body().getData();
                            List<Destination> remoteList = new ArrayList<>();
                            for (PlaceDto dto : dtoList) {
                                String id = String.valueOf(dto.getId());
                                boolean bookmarked = bookmarkedRemoteIds.contains(dto.getId())
                                        || Boolean.TRUE.equals(previousBookmarks.get(id));
                                remoteList.add(mapPlaceDto(dto, bookmarked));
                            }

                            ApiResponse.Meta meta = response.body().getMeta();
                            currentPage = meta != null && meta.getCurrentPage() > 0 ? meta.getCurrentPage() : 1;
                            lastPage = meta != null && meta.getLastPage() > 0 ? meta.getLastPage() : 1;
                            totalPlaces = meta != null && meta.getTotal() > 0 ? meta.getTotal() : remoteList.size();

                            int newCountHint = 0;
                            if (hasLoadedPlacesFromNetwork && previousTotal > 0 && totalPlaces > previousTotal) {
                                newCountHint = totalPlaces - previousTotal;
                            } else if (hasLoadedPlacesFromNetwork && !remoteList.isEmpty()
                                    && previousFirstId != null
                                    && !previousFirstId.equals(remoteList.get(0).getId())) {
                                newCountHint = 1;
                            }

                            cachedPlaceDtos.clear();
                            cachedPlaceDtos.addAll(dtoList);
                            destinations.clear();
                            destinations.addAll(remoteList);
                            if (remoteList.isEmpty()) {
                                bookmarkedRemoteIds.clear();
                            }
                            hasLoadedPlacesFromNetwork = true;
                            hasNewFeedAvailable = false;
                            lastFeedUpdatedAtMs = System.currentTimeMillis();
                            if (forceRefresh) {
                                queryCache.clear();
                            }

                            if (dataCache != null) {
                                dataCache.savePlaces(
                                        cachedPlaceDtos,
                                        currentPage,
                                        lastPage,
                                        totalPlaces,
                                        DEFAULT_PAGE_SIZE
                                );
                            }

                            destinationsLiveData.postValue(getDestinations());
                            feedStatusLiveData.postValue(new FeedState(
                                    FeedStatus.UPDATED,
                                    lastFeedUpdatedAtMs,
                                    newCountHint
                            ));
                            syncBaselinePlacesStamp();
                            SavedRepository.getInstance().syncAfterPlacesLoaded();

                            if (listener != null) {
                                listener.onPlacesPageLoaded(getDestinations(), true, hasMorePages());
                            }
                        } else {
                            feedStatusLiveData.postValue(new FeedState(
                                    ApiClient.isNetworkAvailable(null) ? FeedStatus.ERROR : FeedStatus.OFFLINE_CACHED,
                                    lastFeedUpdatedAtMs,
                                    0
                            ));
                            if (listener != null) {
                                listener.onPlacesPageLoaded(getDestinations(), false, hasMorePages());
                            }
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<PlaceDto>>> call, @NonNull Throwable t) {
                        isLoadingFirstPage = false;
                        feedStatusLiveData.postValue(new FeedState(
                                ApiClient.isNetworkAvailable(null) ? FeedStatus.ERROR : FeedStatus.OFFLINE_CACHED,
                                lastFeedUpdatedAtMs,
                                0
                        ));
                        if (listener != null) {
                            listener.onPlacesPageLoaded(getDestinations(), false, hasMorePages());
                        }
                    }
                });
    }

    /**
     * Loads the next page (12 items) of the default feed and appends to the in-memory & disk cache.
     */
    public void loadNextPlacesPage(@Nullable OnPlacesPageListener listener) {
        if (isLoadingNextPage || isLoadingFirstPage || !hasMorePages()) {
            if (listener != null) {
                listener.onPlacesPageLoaded(getDestinations(), false, hasMorePages());
            }
            return;
        }

        final int targetPage = currentPage + 1;
        isLoadingNextPage = true;

        ApiClient.getApiService().getPlaces(targetPage, DEFAULT_PAGE_SIZE, null, null)
                .enqueue(new Callback<ApiResponse<List<PlaceDto>>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<List<PlaceDto>>> call,
                            @NonNull Response<ApiResponse<List<PlaceDto>>> response
                    ) {
                        isLoadingNextPage = false;
                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isSuccess()
                                && response.body().getData() != null) {

                            Set<String> existingIds = new HashSet<>();
                            for (Destination existing : destinations) {
                                existingIds.add(existing.getId());
                            }

                            List<PlaceDto> dtoList = response.body().getData();
                            for (PlaceDto dto : dtoList) {
                                String id = String.valueOf(dto.getId());
                                if (!existingIds.contains(id)) {
                                    existingIds.add(id);
                                    boolean bookmarked = bookmarkedRemoteIds.contains(dto.getId());
                                    cachedPlaceDtos.add(dto);
                                    destinations.add(mapPlaceDto(dto, bookmarked));
                                }
                            }

                            ApiResponse.Meta meta = response.body().getMeta();
                            currentPage = meta != null && meta.getCurrentPage() > 0 ? meta.getCurrentPage() : targetPage;
                            lastPage = meta != null && meta.getLastPage() > 0 ? meta.getLastPage() : currentPage;
                            totalPlaces = meta != null && meta.getTotal() > 0 ? meta.getTotal() : destinations.size();

                            if (dataCache != null) {
                                dataCache.savePlaces(
                                        cachedPlaceDtos,
                                        currentPage,
                                        lastPage,
                                        totalPlaces,
                                        DEFAULT_PAGE_SIZE
                                );
                            }

                            destinationsLiveData.postValue(getDestinations());
                            if (listener != null) {
                                listener.onPlacesPageLoaded(getDestinations(), true, hasMorePages());
                            }
                        } else if (listener != null) {
                            listener.onPlacesPageLoaded(getDestinations(), false, hasMorePages());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<PlaceDto>>> call, @NonNull Throwable t) {
                        isLoadingNextPage = false;
                        if (listener != null) {
                            listener.onPlacesPageLoaded(getDestinations(), false, hasMorePages());
                        }
                    }
                });
    }

    /**
     * Paginated REST API query for category / search filtering with in-memory caching.
     */
    public void fetchFilteredPlaces(
            int page,
            @Nullable String search,
            @Nullable Long categoryId,
            boolean forceRefresh,
            @Nullable OnFilteredPlacesListener listener
    ) {
        String normalizedSearch = search != null ? search.trim() : "";
        Long normalizedCategoryId = (categoryId != null && categoryId > 0) ? categoryId : null;
        String cacheKey = (normalizedCategoryId != null ? normalizedCategoryId : 0L)
                + "|" + normalizedSearch.toLowerCase(Locale.US);

        CachedQueryEntry cached = queryCache.get(cacheKey);
        if (!forceRefresh && page == 1 && cached != null
                && (System.currentTimeMillis() - cached.cachedAtMs < QUERY_CACHE_TTL_MS)) {
            syncBookmarks(cached.items);
            if (listener != null) {
                listener.onFilteredPlacesLoaded(
                        new ArrayList<>(cached.items),
                        cached.currentPage,
                        cached.lastPage,
                        cached.total,
                        false,
                        cached.currentPage < cached.lastPage
                );
            }
            return;
        }

        if (page > 1 && cached != null && page <= cached.currentPage) {
            syncBookmarks(cached.items);
            if (listener != null) {
                listener.onFilteredPlacesLoaded(
                        new ArrayList<>(cached.items),
                        cached.currentPage,
                        cached.lastPage,
                        cached.total,
                        false,
                        cached.currentPage < cached.lastPage
                );
            }
            return;
        }

        String querySearch = normalizedSearch.isEmpty() ? null : normalizedSearch;
        ApiClient.getApiService().getPlaces(page, DEFAULT_PAGE_SIZE, querySearch, normalizedCategoryId)
                .enqueue(new Callback<ApiResponse<List<PlaceDto>>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<List<PlaceDto>>> call,
                            @NonNull Response<ApiResponse<List<PlaceDto>>> response
                    ) {
                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isSuccess()
                                && response.body().getData() != null) {

                            Map<String, Boolean> previousBookmarks = collectBookmarks();
                            List<PlaceDto> dtoList = response.body().getData();
                            List<Destination> pageItems = new ArrayList<>();
                            for (PlaceDto dto : dtoList) {
                                String id = String.valueOf(dto.getId());
                                boolean bookmarked = bookmarkedRemoteIds.contains(dto.getId())
                                        || Boolean.TRUE.equals(previousBookmarks.get(id));
                                pageItems.add(mapPlaceDto(dto, bookmarked));
                            }

                            ApiResponse.Meta meta = response.body().getMeta();
                            int respPage = meta != null && meta.getCurrentPage() > 0 ? meta.getCurrentPage() : page;
                            int respLast = meta != null && meta.getLastPage() > 0 ? meta.getLastPage() : respPage;
                            int respTotal = meta != null && meta.getTotal() > 0 ? meta.getTotal() : pageItems.size();

                            CachedQueryEntry entry = (page == 1 || cached == null)
                                    ? new CachedQueryEntry()
                                    : cached;
                            if (page == 1) {
                                entry.items.clear();
                            }
                            Set<String> seenIds = new HashSet<>();
                            for (Destination existing : entry.items) {
                                seenIds.add(existing.getId());
                            }
                            for (Destination item : pageItems) {
                                if (!seenIds.contains(item.getId())) {
                                    seenIds.add(item.getId());
                                    entry.items.add(item);
                                }
                            }
                            entry.currentPage = respPage;
                            entry.lastPage = respLast;
                            entry.total = Math.max(respTotal, entry.items.size());
                            entry.cachedAtMs = System.currentTimeMillis();
                            queryCache.put(cacheKey, entry);

                            if (listener != null) {
                                listener.onFilteredPlacesLoaded(
                                        new ArrayList<>(entry.items),
                                        entry.currentPage,
                                        entry.lastPage,
                                        entry.total,
                                        true,
                                        entry.currentPage < entry.lastPage
                                );
                            }
                        } else if (listener != null) {
                            listener.onFilteredPlacesLoaded(Collections.emptyList(), page, page, 0, false, false);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<PlaceDto>>> call, @NonNull Throwable t) {
                        if (listener != null) {
                            listener.onFilteredPlacesLoaded(Collections.emptyList(), page, page, 0, false, false);
                        }
                    }
                });
    }

    public void fetchCategories(boolean forceRefresh, @Nullable OnCategoriesLoadedListener listener) {
        boolean cacheFresh = dataCache != null && dataCache.isCategoriesFresh() && !cachedCategories.isEmpty();
        if (!forceRefresh && (cacheFresh || hasLoadedCategoriesFromNetwork)) {
            if (listener != null) {
                listener.onCategoriesLoaded(getCategoryChips(), false);
            }
            return;
        }

        ApiClient.getApiService().getCategories().enqueue(new Callback<ApiResponse<List<CategoryDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<CategoryDto>>> call,
                    @NonNull Response<ApiResponse<List<CategoryDto>>> response
            ) {
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().isSuccess()
                        && response.body().getData() != null) {

                    List<CategoryDto> rawList = response.body().getData();
                    List<CategoryChip> chips = buildCategoryChips(rawList);

                    cachedCategories.clear();
                    cachedCategories.addAll(chips);
                    hasLoadedCategoriesFromNetwork = true;
                    if (dataCache != null) {
                        dataCache.saveCategories(rawList);
                    }
                    categoriesLiveData.postValue(getCategoryChips());

                    if (listener != null) {
                        listener.onCategoriesLoaded(getCategoryChips(), true);
                    }
                } else if (listener != null) {
                    listener.onCategoriesLoaded(getCategoryChips(), false);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<CategoryDto>>> call, @NonNull Throwable t) {
                if (listener != null) {
                    listener.onCategoriesLoaded(getCategoryChips(), false);
                }
            }
        });
    }

    public void fetchProvinces(boolean forceRefresh, @Nullable OnProvincesLoadedListener listener) {
        boolean cacheFresh = dataCache != null && dataCache.isProvincesFresh() && !cachedProvinces.isEmpty();
        if (!forceRefresh && (cacheFresh || hasLoadedProvincesFromNetwork)) {
            if (listener != null) {
                listener.onProvincesLoaded(getProvinces(), false);
            }
            return;
        }

        ApiClient.getApiService().getProvinces().enqueue(new Callback<ApiResponse<List<ProvinceDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<ProvinceDto>>> call,
                    @NonNull Response<ApiResponse<List<ProvinceDto>>> response
            ) {
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().isSuccess()
                        && response.body().getData() != null) {

                    List<ProvinceDto> rawList = response.body().getData();
                    List<ProvinceDto> sorted = sortProvinces(rawList);

                    cachedProvinces.clear();
                    cachedProvinces.addAll(sorted);
                    hasLoadedProvincesFromNetwork = true;
                    if (dataCache != null) {
                        dataCache.saveProvinces(rawList);
                    }
                    provincesLiveData.postValue(getProvinces());

                    if (listener != null) {
                        listener.onProvincesLoaded(getProvinces(), true);
                    }
                } else if (listener != null) {
                    listener.onProvincesLoaded(getProvinces(), false);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<ProvinceDto>>> call, @NonNull Throwable t) {
                if (listener != null) {
                    listener.onProvincesLoaded(getProvinces(), false);
                }
            }
        });
    }

    public void toggleFavoriteRemote(Context context, Destination destination) {
        if (context == null || destination == null || destination.getRemoteId() <= 0) {
            return;
        }
        if (destination.isBookmarked()) {
            bookmarkedRemoteIds.add(destination.getRemoteId());
        } else {
            bookmarkedRemoteIds.remove(destination.getRemoteId());
        }
        syncBookmarkStateAcrossCaches(destination.getId(), destination.isBookmarked());

        if (!SessionManager.getInstance(context).isLoggedIn()) {
            return;
        }
        ApiClient.getApiService().toggleFavorite(destination.getRemoteId())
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
                            boolean fav = response.body().getData().isFavorite();
                            destination.setBookmarked(fav);
                            if (fav) {
                                bookmarkedRemoteIds.add(destination.getRemoteId());
                            } else {
                                bookmarkedRemoteIds.remove(destination.getRemoteId());
                            }
                            syncBookmarkStateAcrossCaches(destination.getId(), fav);
                            SavedRepository.getInstance().setSavedByDestinationId(destination.getId(), fav);
                            destinationsLiveData.postValue(getDestinations());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<FavoriteToggleData>> call, @NonNull Throwable t) {
                        // Keep optimistic local toggle state
                    }
                });
    }

    private void syncBookmarkStateAcrossCaches(String destinationId, boolean bookmarked) {
        for (Destination dest : destinations) {
            if (dest.getId().equals(destinationId)) {
                dest.setBookmarked(bookmarked);
            }
        }
        for (CachedQueryEntry entry : queryCache.values()) {
            for (Destination dest : entry.items) {
                if (dest.getId().equals(destinationId)) {
                    dest.setBookmarked(bookmarked);
                }
            }
        }
    }

    private void syncBookmarks(List<Destination> items) {
        for (Destination item : items) {
            if (item.getRemoteId() > 0) {
                item.setBookmarked(bookmarkedRemoteIds.contains(item.getRemoteId()));
            }
        }
    }

    private Map<String, Boolean> collectBookmarks() {
        Map<String, Boolean> map = new HashMap<>();
        for (Destination existing : destinations) {
            map.put(existing.getId(), existing.isBookmarked());
        }
        return map;
    }

    private List<CategoryChip> buildCategoryChips(@NonNull List<CategoryDto> rawList) {
        List<CategoryDto> active = new ArrayList<>();
        for (CategoryDto dto : rawList) {
            if (dto.getName() != null && dto.getPlacesCount() > 0) {
                active.add(dto);
            }
        }
        active.sort((a, b) -> Integer.compare(b.getPlacesCount(), a.getPlacesCount()));

        List<CategoryChip> chips = new ArrayList<>();
        chips.add(new CategoryChip(0L, "All", "All", 0, false));
        for (CategoryDto dto : active) {
            chips.add(new CategoryChip(
                    dto.getId(),
                    dto.getName(),
                    dto.getName(),
                    resolveDotColor(dto.getName()),
                    true
            ));
        }
        return chips;
    }

    private List<ProvinceDto> sortProvinces(@NonNull List<ProvinceDto> rawList) {
        List<ProvinceDto> sorted = new ArrayList<>(rawList);
        sorted.sort((a, b) -> {
            int byPlaces = Integer.compare(b.getPlacesCount(), a.getPlacesCount());
            if (byPlaces != 0) {
                return byPlaces;
            }
            String nameA = a.getName() != null ? a.getName() : "";
            String nameB = b.getName() != null ? b.getName() : "";
            return nameA.compareToIgnoreCase(nameB);
        });
        return sorted;
    }

    private Destination mapPlaceDto(PlaceDto dto, boolean bookmarked) {
        String rawCategory = dto.getCategoryName() != null && !dto.getCategoryName().isEmpty()
                ? dto.getCategoryName()
                : "Historical";
        String mappedCategory = mapCategory(rawCategory, dto.getName());
        String province = dto.getProvinceName() != null && !dto.getProvinceName().isEmpty()
                ? dto.getProvinceName()
                : "Cambodia";

        String duration = dto.getDuration() != null && !dto.getDuration().isEmpty()
                ? dto.getDuration()
                : "2 - 3 Hours";
        String bestTime = dto.getBestTime() != null && !dto.getBestTime().isEmpty()
                ? dto.getBestTime()
                : "Morning";

        List<String> tags = new ArrayList<>();
        tags.add(rawCategory);
        if (dto.isFeatured()) {
            tags.add("Featured");
        }

        int price = parsePrice(dto.getPrice());
        String priceLabel = dto.getPrice() != null && !dto.getPrice().isEmpty()
                ? dto.getPrice()
                : (price > 0 ? "$" + price : "Free Entry");
        String reviewFormatted = formatReviewCount(dto.getReviewsCount());

        return new Destination(
                String.valueOf(dto.getId()),
                dto.getId(),
                dto.getName(),
                province,
                mappedCategory,
                dto.getCategoryId(),
                rawCategory,
                dto.getRating() > 0 ? dto.getRating() : 4.7,
                reviewFormatted,
                duration,
                bestTime,
                resolveOverlayIcon(mappedCategory),
                tags,
                mappedCategory,
                price,
                priceLabel,
                resolveFallbackImage(mappedCategory, province),
                dto.getImageUrl(),
                dto.getDescription(),
                dto.getAddress(),
                bestTime,
                duration,
                dto.getCoordinates(),
                dto.getLatitude(),
                dto.getLongitude(),
                bookmarked
        );
    }

    private int resolveDotColor(String categoryName) {
        String lower = categoryName.toLowerCase(Locale.US);
        if (lower.contains("beach") || lower.contains("island")) {
            return R.color.traveller_dot_beaches;
        }
        if (lower.contains("nature") || lower.contains("eco") || lower.contains("adventure") || lower.contains("wildlife")) {
            return R.color.traveller_dot_nature;
        }
        if (lower.contains("temple") || lower.contains("historical") || lower.contains("palace")) {
            return R.color.traveller_dot_historical;
        }
        return R.color.traveller_dot_culture;
    }

    private String mapCategory(String rawCategory, String name) {
        String catLower = rawCategory != null ? rawCategory.toLowerCase(Locale.US) : "";
        String nameLower = name != null ? name.toLowerCase(Locale.US) : "";

        if (catLower.contains("beach") || catLower.contains("island")
                || nameLower.contains("koh ") || nameLower.contains("beach") || nameLower.contains("island")) {
            return "Beaches";
        }
        if (catLower.contains("temple") || catLower.contains("historical")) {
            return "Historical";
        }
        if (catLower.contains("nature") || catLower.contains("eco") || catLower.contains("adventure") || catLower.contains("wildlife")) {
            return "Nature";
        }
        return "Culture";
    }

    @DrawableRes
    private int resolveOverlayIcon(String mappedCategory) {
        if ("Beaches".equals(mappedCategory)) {
            return R.drawable.ic_boat;
        }
        if ("Nature".equals(mappedCategory)) {
            return R.drawable.ic_badge_forest;
        }
        if ("Culture".equals(mappedCategory)) {
            return R.drawable.ic_badge_culture;
        }
        return R.drawable.ic_badge_sunrise;
    }

    @DrawableRes
    private int resolveFallbackImage(String mappedCategory, String province) {
        String provLower = province != null ? province.toLowerCase(Locale.US) : "";
        if ("Beaches".equals(mappedCategory) || provLower.contains("sihanouk")) {
            return R.drawable.img_koh_rong;
        }
        if ("Nature".equals(mappedCategory) || provLower.contains("kampot")) {
            return R.drawable.img_kampot;
        }
        if ("Culture".equals(mappedCategory) || provLower.contains("phnom penh")) {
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

    private void seedDefaultCategories() {
        cachedCategories.clear();
        cachedCategories.addAll(Arrays.asList(
                new CategoryChip("All", "All", 0, false),
                new CategoryChip("Historical", "Historical", R.color.traveller_dot_historical, true),
                new CategoryChip("Nature", "Nature", R.color.traveller_dot_nature, true),
                new CategoryChip("Culture", "Culture", R.color.traveller_dot_culture, true),
                new CategoryChip("Beaches", "Beaches", R.color.traveller_dot_beaches, true)
        ));
    }

    private void seedDestinations() {
        destinations.clear();
        destinations.add(new Destination(
                "koh_rong",
                "Koh Rong Island",
                "Preah Sihanouk Province",
                "Beaches",
                4.8,
                "2.5k",
                "45m Catamaran",
                "45m Fast Catamaran",
                R.drawable.ic_boat,
                Arrays.asList("White Sand", "Crystal Water"),
                "Bioluminescent",
                45,
                R.drawable.img_koh_rong,
                false
        ));
        destinations.add(new Destination(
                "angkor_wat",
                "Angkor Wat Heritage",
                "Siem Reap Province",
                "Historical",
                4.9,
                "8.1k",
                "Guided Sunrise",
                "Guided Sunrise Tour",
                R.drawable.ic_badge_sunrise,
                Arrays.asList("UNESCO", "Sunrise Tour"),
                "Historical",
                37,
                R.drawable.img_angkor_wat,
                false
        ));
        destinations.add(new Destination(
                "bokor_park",
                "Bokor National Park",
                "Kampot Province",
                "Nature",
                4.7,
                "1.2k",
                "Cloud Forest",
                "Cloud Forest Trail",
                R.drawable.ic_badge_forest,
                Collections.singletonList("Mist Mountains"),
                "Hiking",
                39,
                R.drawable.img_kampot,
                false
        ));
        destinations.add(new Destination(
                "royal_palace",
                "Royal Palace Heritage",
                "Phnom Penh",
                "Culture",
                4.6,
                "3.2k",
                "10m Cyclo",
                "10m City Cyclo",
                R.drawable.ic_badge_culture,
                Arrays.asList("Silver Pagoda", "Riverfront"),
                "Culture",
                22,
                R.drawable.img_phnom_penh,
                false
        ));
    }
}
