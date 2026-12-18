package com.example.smarttourismapp.ui.traveller;

import com.example.smarttourismapp.ui.traveller.account.PlaceReviewsFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.booking.BookingFormFragment;
import com.example.smarttourismapp.ui.traveller.trips.AddToTrip;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.model.DestinationDetailData;
import com.example.smarttourismapp.ui.adapters.DetailGalleryAdapter;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TravellerDestinationDetailFragment extends Fragment {

    public static final String RESULT_BOOKMARK_KEY = "destination_bookmark_changed";
    public static final String RESULT_DEST_ID = "result_dest_id";
    public static final String RESULT_BOOKMARKED = "result_bookmarked";

    private static final String ARG_ID = "arg_id";
    private static final String ARG_REMOTE_ID = "arg_remote_id";
    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_PROVINCE = "arg_province";
    private static final String ARG_CATEGORY = "arg_category";
    private static final String ARG_RAW_CATEGORY = "arg_raw_category";
    private static final String ARG_RATING = "arg_rating";
    private static final String ARG_REVIEWS = "arg_reviews";
    private static final String ARG_PRICE = "arg_price";
    private static final String ARG_PRICE_LABEL = "arg_price_label";
    private static final String ARG_IMAGE = "arg_image";
    private static final String ARG_IMAGE_URL = "arg_image_url";
    private static final String ARG_DESCRIPTION = "arg_description";
    private static final String ARG_ADDRESS = "arg_address";
    private static final String ARG_BEST_TIME = "arg_best_time";
    private static final String ARG_DURATION = "arg_duration";
    private static final String ARG_LATITUDE = "arg_latitude";
    private static final String ARG_LONGITUDE = "arg_longitude";
    private static final String ARG_BOOKMARKED = "arg_bookmarked";

    private String destinationId;
    private long remoteId;
    private String title;
    private String province;
    private String category;
    private String rawCategory;
    private double rating;
    private String reviewCount;
    private int pricePerDay;
    private String priceLabel;
    @DrawableRes
    private int imageResId;
    private String imageUrl;
    private String description;
    private String address;
    private String bestTime;
    private String duration;
    private double latitude;
    private double longitude;
    private boolean isBookmarked;

    private ImageButton btnFavorite;
    private LinearLayout layoutDots;
    private ViewPager2 vpGallery;
    private ViewPager2.OnPageChangeCallback galleryPageCallback;
    /** Gallery auto-play: slide to the next picture every few seconds, always forward. */
    private static final long GALLERY_AUTO_PLAY_MS = 3500L;
    private final Handler galleryHandler = new Handler(Looper.getMainLooper());
    private boolean galleryTouched;
    private final Runnable galleryAutoPlay = new Runnable() {
        @Override
        public void run() {
            if (vpGallery == null || !(vpGallery.getAdapter() instanceof DetailGalleryAdapter)) {
                return;
            }
            DetailGalleryAdapter adapter = (DetailGalleryAdapter) vpGallery.getAdapter();
            if (adapter.isLooping() && !galleryTouched && isResumed()) {
                vpGallery.setCurrentItem(vpGallery.getCurrentItem() + 1, true);
            }
        }
    };
    private TextView tvHeaderTitle;
    private TextView tvShortLocation;
    private TextView tvDetailTitle;
    private TextView tvDetailRating;
    private TextView tvDetailReviews;
    private TextView tvTagline;
    private ChipGroup chipGroupDetailTags;
    private TextView tvAboutDescription;
    private LinearLayout llHighlights;
    private TextView btnBookPackage;
    private View skeletonDetail;
    private View contentDetail;
    private SwipeRefreshLayout swipeRefresh;
    private FavoriteActionHelper favoriteActionHelper;

    public TravellerDestinationDetailFragment() {
    }

    public static TravellerDestinationDetailFragment newInstance(@NonNull Destination destination) {
        TravellerDestinationDetailFragment fragment = new TravellerDestinationDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, destination.getId());
        args.putLong(ARG_REMOTE_ID, destination.getRemoteId());
        args.putString(ARG_TITLE, destination.getTitle());
        args.putString(ARG_PROVINCE, destination.getProvince());
        args.putString(ARG_CATEGORY, destination.getCategory());
        args.putString(ARG_RAW_CATEGORY, destination.getRawCategoryName());
        args.putDouble(ARG_RATING, destination.getRating());
        args.putString(ARG_REVIEWS, destination.getReviewCount());
        args.putInt(ARG_PRICE, destination.getPricePerDay());
        args.putString(ARG_PRICE_LABEL, destination.getPriceLabel());
        args.putInt(ARG_IMAGE, destination.getImageResId());
        args.putString(ARG_IMAGE_URL, destination.getImageUrl());
        args.putString(ARG_DESCRIPTION, destination.getDescription());
        args.putString(ARG_ADDRESS, destination.getAddress());
        args.putString(ARG_BEST_TIME, destination.getBestTime());
        args.putString(ARG_DURATION, destination.getDuration());
        args.putDouble(ARG_LATITUDE, destination.getLatitude());
        args.putDouble(ARG_LONGITUDE, destination.getLongitude());
        args.putBoolean(ARG_BOOKMARKED, destination.isBookmarked());
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_traveller_destination_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        readArguments(savedInstanceState);

        ImageButton btnBack = view.findViewById(R.id.btnBack);
        tvHeaderTitle = view.findViewById(R.id.tvHeaderTitle);
        btnFavorite = view.findViewById(R.id.btnFavorite);
        ImageButton btnShare = view.findViewById(R.id.btnShare);

        vpGallery = view.findViewById(R.id.vpGallery);
        layoutDots = view.findViewById(R.id.layoutDots);
        tvShortLocation = view.findViewById(R.id.tvShortLocation);
        tvDetailTitle = view.findViewById(R.id.tvDetailTitle);
        tvDetailRating = view.findViewById(R.id.tvDetailRating);
        tvDetailReviews = view.findViewById(R.id.tvDetailReviews);
        tvTagline = view.findViewById(R.id.tvTagline);
        chipGroupDetailTags = view.findViewById(R.id.chipGroupDetailTags);
        tvAboutDescription = view.findViewById(R.id.tvAboutDescription);
        llHighlights = view.findViewById(R.id.llHighlights);
        TextView btnViewOnMap = view.findViewById(R.id.btnViewOnMap);
        btnBookPackage = view.findViewById(R.id.btnBookPackage);
        skeletonDetail = view.findViewById(R.id.skeletonDetail);
        contentDetail = view.findViewById(R.id.contentDetail);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(() -> {
                swipeRefresh.setRefreshing(false);
                SkeletonHelper.showSkeleton(skeletonDetail, contentDetail);
                if (remoteId > 0) {
                    fetchPlaceDetailsFromApi(remoteId, true);
                } else {
                    view.postDelayed(() -> {
                        if (isAdded()) {
                            bindInitialUi();
                            SkeletonHelper.hideSkeleton(skeletonDetail, contentDetail, true);
                        }
                    }, 350);
                }
            });
        }

        bindInitialUi();

        btnBack.setOnClickListener(v -> navigateBack());
        btnFavorite.setOnClickListener(v -> toggleBookmark());
        favoriteActionHelper = new FavoriteActionHelper(this, view);
        btnShare.setOnClickListener(v -> shareDestination());
        btnViewOnMap.setOnClickListener(v -> openOnMap());
        btnBookPackage.setOnClickListener(v -> openBooking());
        view.findViewById(R.id.btnAddToTrip).setOnClickListener(v -> {
            if (remoteId > 0) {
                AddToTrip.start(this, remoteId, title);
            }
        });
        View.OnClickListener openReviews = v -> {
            if (remoteId > 0) {
                TravellerNav.push(this, PlaceReviewsFragment.newInstance(remoteId, title));
            }
        };
        view.findViewById(R.id.btnReviews).setOnClickListener(openReviews);
        tvDetailReviews.setOnClickListener(openReviews);

        if (remoteId > 0) {
            PlaceDto cachedDetail = DestinationRepository.getInstance().getCachedPlaceDetail(remoteId, false);
            if (cachedDetail != null) {
                applyPlaceDto(cachedDetail);
            } else {
                SkeletonHelper.showSkeleton(skeletonDetail, contentDetail);
                fetchPlaceDetailsFromApi(remoteId, false);
            }
        }

        SavedRepository.getInstance()
                .getSavedPlacesLiveData()
                .observe(getViewLifecycleOwner(), savedPlaces -> {
                    Destination latest = DestinationRepository.getInstance().getDestinationById(destinationId);
                    if (latest != null) {
                        isBookmarked = latest.isBookmarked();
                        updateFavoriteIcon();
                    }
                });
    }

    private void bindInitialUi() {
        DestinationDetailData detailData = DestinationDetailData.forDestination(
                destinationId,
                title,
                province,
                rawCategory != null && !rawCategory.isEmpty() ? rawCategory : category,
                imageResId
        );

        tvHeaderTitle.setText(title);
        tvDetailTitle.setText(title);
        tvShortLocation.setText(address != null && !address.isEmpty() ? address : province);
        tvDetailRating.setText(String.format(Locale.US, "%.1f", rating));
        tvDetailReviews.setText(getString(R.string.detail_reviews_format, reviewCount));

        if (bestTime != null && !bestTime.isEmpty()) {
            tvTagline.setText(duration != null && !duration.isEmpty()
                    ? bestTime + " • " + duration
                    : bestTime);
        } else {
            tvTagline.setText(detailData.getTagline());
        }

        tvAboutDescription.setText(description != null && !description.isEmpty()
                ? description
                : detailData.getAboutDescription());

        if (pricePerDay > 0) {
            btnBookPackage.setText(getString(R.string.detail_book_package_format, pricePerDay));
        } else if (priceLabel != null && !priceLabel.isEmpty()) {
            btnBookPackage.setText(priceLabel);
        } else {
            btnBookPackage.setText(R.string.detail_book_package_format);
        }

        updateFavoriteIcon();

        if (imageUrl != null && !imageUrl.isEmpty()) {
            List<String> urls = new ArrayList<>();
            urls.add(imageUrl);
            bindGalleryUrls(urls);
        } else {
            attachGallery(new DetailGalleryAdapter(detailData.getGalleryImages()));
        }

        List<String> tags = buildTagsList(rawCategory, province, duration, false, detailData.getTags());
        bindDetailTags(chipGroupDetailTags, tags);
        bindHighlights(llHighlights, buildHighlightsList(bestTime, duration, priceLabel, detailData.getHighlights()));
    }

    private void fetchPlaceDetailsFromApi(long placeId, boolean forceRefresh) {
        if (!forceRefresh) {
            PlaceDto cached = DestinationRepository.getInstance().getCachedPlaceDetail(placeId, false);
            if (cached != null) {
                applyPlaceDto(cached);
                SkeletonHelper.hideSkeleton(skeletonDetail, contentDetail, true);
                return;
            }
        }
        ApiClient.getApiService().getPlaceDetail(placeId).enqueue(new Callback<ApiResponse<PlaceDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<PlaceDto>> call,
                    @NonNull Response<ApiResponse<PlaceDto>> response
            ) {
                if (!isAdded()) {
                    return;
                }
                if (!response.isSuccessful() || response.body() == null || response.body().getData() == null) {
                    PlaceDto stale = DestinationRepository.getInstance().getCachedPlaceDetail(placeId, true);
                    if (stale != null) {
                        applyPlaceDto(stale);
                    }
                    SkeletonHelper.hideSkeleton(skeletonDetail, contentDetail, true);
                    return;
                }
                PlaceDto place = response.body().getData();
                DestinationRepository.getInstance().savePlaceDetail(place);
                applyPlaceDto(place);
                SkeletonHelper.hideSkeleton(skeletonDetail, contentDetail, true);
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<PlaceDto>> call, @NonNull Throwable t) {
                if (isAdded()) {
                    PlaceDto stale = DestinationRepository.getInstance().getCachedPlaceDetail(placeId, true);
                    if (stale != null) {
                        applyPlaceDto(stale);
                    }
                    SkeletonHelper.hideSkeleton(skeletonDetail, contentDetail, true);
                }
            }
        });
    }

    private void applyPlaceDto(@NonNull PlaceDto place) {
        if (place.getName() != null && !place.getName().isEmpty()) {
            title = place.getName();
            tvHeaderTitle.setText(title);
            tvDetailTitle.setText(title);
        }
        if (place.getProvinceName() != null && !place.getProvinceName().isEmpty()) {
            province = place.getProvinceName();
        }
        if (place.getAddress() != null && !place.getAddress().isEmpty()) {
            address = place.getAddress();
            tvShortLocation.setText(address);
        } else {
            tvShortLocation.setText(province);
        }
        if (place.getRating() > 0) {
            rating = place.getRating();
            tvDetailRating.setText(String.format(Locale.US, "%.1f", rating));
        }
        if (place.getReviewsCount() > 0) {
            reviewCount = place.getReviewsCount() >= 1000
                    ? String.format(Locale.US, "%.1fk", place.getReviewsCount() / 1000.0)
                    : String.valueOf(place.getReviewsCount());
            tvDetailReviews.setText(getString(R.string.detail_reviews_format, reviewCount));
        }
        if (place.getBestTime() != null) {
            bestTime = place.getBestTime();
        }
        if (place.getDuration() != null) {
            duration = place.getDuration();
        }
        if (bestTime != null && !bestTime.isEmpty()) {
            tvTagline.setText(duration != null && !duration.isEmpty()
                    ? bestTime + " • " + duration
                    : bestTime);
        }
        if (place.getDescription() != null && !place.getDescription().isEmpty()) {
            StringBuilder about = new StringBuilder(place.getDescription());
            if (place.getProvinceDetail() != null
                    && place.getProvinceDetail().getDescription() != null
                    && !place.getProvinceDetail().getDescription().isEmpty()) {
                about.append("\n\n").append(getString(R.string.fmt_label_value,
                        province, place.getProvinceDetail().getDescription()));
            }
            tvAboutDescription.setText(about.toString());
        }
        if (place.getPrice() != null && !place.getPrice().isEmpty()) {
            priceLabel = place.getPrice();
            if (priceLabel.toLowerCase(Locale.US).contains("free")) {
                btnBookPackage.setText(R.string.dest_btn_free_entry_plan);
            } else {
                btnBookPackage.setText(getString(R.string.dest_btn_visit_price, priceLabel));
            }
        }
        if (place.getLatitude() != 0 || place.getLongitude() != 0) {
            latitude = place.getLatitude();
            longitude = place.getLongitude();
        }

        String catName = place.getCategoryName() != null ? place.getCategoryName() : rawCategory;
        List<String> tags = buildTagsList(catName, province, duration, place.isFeatured(), null);
        bindDetailTags(chipGroupDetailTags, tags);
        bindHighlights(llHighlights, buildHighlightsList(bestTime, duration, priceLabel, null));

        List<String> urls = new ArrayList<>();
        if (place.getImages() != null) {
            for (String url : place.getImages()) {
                if (url != null && !url.isEmpty() && !urls.contains(url)) {
                    urls.add(url);
                }
            }
        }
        if (urls.isEmpty() && place.getImageUrl() != null && !place.getImageUrl().isEmpty()) {
            urls.add(place.getImageUrl());
        }
        if (place.getGallery() != null) {
            for (PlaceDto.GalleryItem item : place.getGallery()) {
                if ("image".equalsIgnoreCase(item.getType()) && item.getUrl() != null && !item.getUrl().isEmpty()) {
                    if (!urls.contains(item.getUrl())) {
                        urls.add(item.getUrl());
                    }
                }
            }
        }
        if (!urls.isEmpty()) {
            bindGalleryUrls(urls);
        }
    }

    private List<String> buildTagsList(
            String categoryName,
            String provinceName,
            String durationStr,
            boolean featured,
            @Nullable List<String> fallbackTags
    ) {
        List<String> tags = new ArrayList<>();
        if (categoryName != null && !categoryName.isEmpty()) {
            tags.add(categoryName);
        }
        if (provinceName != null && !provinceName.isEmpty() && !tags.contains(provinceName)) {
            tags.add(provinceName);
        }
        if (durationStr != null && !durationStr.isEmpty()) {
            tags.add(durationStr);
        }
        if (featured) {
            tags.add(getString(R.string.dc_featured));
        }
        if (tags.isEmpty() && fallbackTags != null) {
            tags.addAll(fallbackTags);
        }
        return tags;
    }

    private List<DestinationDetailData.HighlightItem> buildHighlightsList(
            String bestTimeStr,
            String durationStr,
            String priceStr,
            @Nullable List<DestinationDetailData.HighlightItem> fallback
    ) {
        if (remoteId <= 0 && fallback != null) {
            return fallback;
        }
        List<DestinationDetailData.HighlightItem> items = new ArrayList<>();
        items.add(new DestinationDetailData.HighlightItem(
                R.drawable.ic_hl_sun,
                bestTimeStr != null && !bestTimeStr.isEmpty() ? shortLabel(bestTimeStr) : getString(R.string.dest_highlight_best_morning)
        ));
        items.add(new DestinationDetailData.HighlightItem(
                R.drawable.ic_hl_camera,
                durationStr != null && !durationStr.isEmpty() ? durationStr : getString(R.string.dest_highlight_default_duration)
        ));
        items.add(new DestinationDetailData.HighlightItem(
                R.drawable.ic_hl_temple,
                priceStr != null && !priceStr.isEmpty() ? priceStr : (pricePerDay > 0 ? "$" + pricePerDay : getString(R.string.dest_highlight_free_entry))
        ));
        items.add(new DestinationDetailData.HighlightItem(
                R.drawable.ic_hl_mountain,
                province != null ? province : getString(R.string.dest_highlight_default_province)
        ));
        return items;
    }

    private String shortLabel(String text) {
        int paren = text.indexOf('(');
        if (paren > 0) {
            return text.substring(0, paren).trim();
        }
        return text;
    }

    private void bindGalleryUrls(List<String> urls) {
        attachGallery(new DetailGalleryAdapter(urls, imageResId));
    }

    private void attachGallery(DetailGalleryAdapter adapter) {
        // The gallery is rebound when the API answers and on every live refresh:
        // stay on the picture being shown when it still exists.
        int keepIndex = 0;
        if (vpGallery.getAdapter() instanceof DetailGalleryAdapter) {
            DetailGalleryAdapter previous = (DetailGalleryAdapter) vpGallery.getAdapter();
            keepIndex = previous.toRealIndex(vpGallery.getCurrentItem());
        }
        int count = adapter.getRealCount();
        if (keepIndex >= count) {
            keepIndex = 0;
        }

        // Replace the page callback instead of stacking one per bind.
        if (galleryPageCallback != null) {
            vpGallery.unregisterOnPageChangeCallback(galleryPageCallback);
        }
        vpGallery.setAdapter(adapter);
        vpGallery.setCurrentItem(adapter.getStartPosition(keepIndex), false);
        setupCarouselDots(count, keepIndex);

        galleryPageCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                setupCarouselDots(count, adapter.toRealIndex(position));
                scheduleGalleryAutoPlay();
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                // Hold auto-play while a finger is on the gallery, then start counting again.
                if (state == ViewPager2.SCROLL_STATE_DRAGGING) {
                    galleryTouched = true;
                    stopGalleryAutoPlay();
                } else if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    galleryTouched = false;
                    scheduleGalleryAutoPlay();
                }
            }
        };
        vpGallery.registerOnPageChangeCallback(galleryPageCallback);
        scheduleGalleryAutoPlay();
    }

    private void scheduleGalleryAutoPlay() {
        stopGalleryAutoPlay();
        if (vpGallery == null || !isResumed() || galleryTouched || animationsDisabled()
                || !(vpGallery.getAdapter() instanceof DetailGalleryAdapter)
                || !((DetailGalleryAdapter) vpGallery.getAdapter()).isLooping()) {
            return;
        }
        galleryHandler.postDelayed(galleryAutoPlay, GALLERY_AUTO_PLAY_MS);
    }

    private void stopGalleryAutoPlay() {
        galleryHandler.removeCallbacks(galleryAutoPlay);
    }

    /** Respect "Remove animations" in the device's accessibility settings. */
    private boolean animationsDisabled() {
        return Settings.Global.getFloat(requireContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
    }

    private void openOnMap() {
        String uriStr;
        if (latitude != 0.0 || longitude != 0.0) {
            uriStr = String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)",
                    latitude, longitude, latitude, longitude, Uri.encode(title));
        } else {
            uriStr = "geo:0,0?q=" + Uri.encode(title + ", " + province + ", Cambodia");
        }
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uriStr));
        if (mapIntent.resolveActivity(requireContext().getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            ActionMessage.showInfo(this, title + " • " + (address != null && !address.isEmpty() ? address : province));
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(ARG_BOOKMARKED, isBookmarked);
    }

    private void readArguments(@Nullable Bundle savedInstanceState) {
        Bundle args = getArguments();
        if (args != null) {
            destinationId = args.getString(ARG_ID, "koh_rong");
            remoteId = args.getLong(ARG_REMOTE_ID, 0L);
            title = args.getString(ARG_TITLE, "Koh Rong Island");
            province = args.getString(ARG_PROVINCE, "Preah Sihanouk Province");
            category = args.getString(ARG_CATEGORY, "Beaches");
            rawCategory = args.getString(ARG_RAW_CATEGORY, category);
            rating = args.getDouble(ARG_RATING, 4.8);
            reviewCount = args.getString(ARG_REVIEWS, "2.5k");
            pricePerDay = args.getInt(ARG_PRICE, 45);
            priceLabel = args.getString(ARG_PRICE_LABEL, "$" + pricePerDay);
            imageResId = args.getInt(ARG_IMAGE, R.drawable.img_koh_rong);
            imageUrl = args.getString(ARG_IMAGE_URL, null);
            description = args.getString(ARG_DESCRIPTION, null);
            address = args.getString(ARG_ADDRESS, null);
            bestTime = args.getString(ARG_BEST_TIME, null);
            duration = args.getString(ARG_DURATION, null);
            latitude = args.getDouble(ARG_LATITUDE, 0.0);
            longitude = args.getDouble(ARG_LONGITUDE, 0.0);
            isBookmarked = args.getBoolean(ARG_BOOKMARKED, false);
        }
        for (Destination destination : DestinationRepository.getInstance().getDestinations()) {
            if (destination.getId().equals(destinationId)) {
                isBookmarked = destination.isBookmarked();
                break;
            }
        }
        if (savedInstanceState != null) {
            isBookmarked = savedInstanceState.getBoolean(ARG_BOOKMARKED, isBookmarked);
        }
    }

    private void navigateBack() {
        if (!isAdded()) {
            return;
        }
        requireActivity().getSupportFragmentManager().popBackStack();
    }

    private void setupCarouselDots(int count, int activePosition) {
        layoutDots.removeAllViews();
        int activeWidth = dpToPx(18);
        int inactiveSize = dpToPx(6);
        int dotHeight = dpToPx(6);
        int margin = dpToPx(4);

        for (int index = 0; index < count; index++) {
            View dot = new View(requireContext());
            boolean isActive = (index == activePosition);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    isActive ? activeWidth : inactiveSize,
                    dotHeight
            );
            params.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(
                    isActive ? R.drawable.bg_detail_dot_active : R.drawable.bg_detail_dot_inactive
            );
            layoutDots.addView(dot);
        }
    }

    private void bindDetailTags(ChipGroup chipGroup, List<String> tags) {
        chipGroup.removeAllViews();
        int padH = dpToPx(14);
        int padV = dpToPx(6);

        for (String tag : tags) {
            TextView tv = new TextView(requireContext());
            tv.setText(tag);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            tv.setIncludeFontPadding(false);
            tv.setPadding(padH, padV, padH, padV);
            tv.setBackgroundResource(R.drawable.bg_detail_chip_pill);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.traveller_badge_blue_text));
            chipGroup.addView(tv);
        }
    }

    private void bindHighlights(LinearLayout container, List<DestinationDetailData.HighlightItem> highlights) {
        container.removeAllViews();
        int boxSize = dpToPx(58);
        int iconSize = dpToPx(24);
        int topMarginLabel = dpToPx(8);

        for (DestinationDetailData.HighlightItem item : highlights) {
            LinearLayout column = new LinearLayout(requireContext());
            LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            );
            column.setLayoutParams(colParams);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER_HORIZONTAL);
            column.setClickable(true);
            column.setFocusable(true);
            column.setOnClickListener(v -> ActionMessage.showInfo(this, item.getLabel() + " at " + title));

            FrameLayout iconBox = new FrameLayout(requireContext());
            LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(boxSize, boxSize);
            iconBox.setLayoutParams(boxParams);
            iconBox.setBackgroundResource(R.drawable.bg_detail_highlight_box);

            ImageView icon = new ImageView(requireContext());
            FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(iconSize, iconSize);
            iconParams.gravity = Gravity.CENTER;
            icon.setLayoutParams(iconParams);
            icon.setImageResource(item.getIconResId());
            iconBox.addView(icon);

            TextView label = new TextView(requireContext());
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            labelParams.topMargin = topMarginLabel;
            label.setLayoutParams(labelParams);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(2);
            label.setText(item.getLabel());
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            label.setTextColor(ContextCompat.getColor(requireContext(), R.color.traveller_text_dark));

            column.addView(iconBox);
            column.addView(label);
            container.addView(column);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        scheduleGalleryAutoPlay();
    }

    @Override
    public void onPause() {
        stopGalleryAutoPlay();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        stopGalleryAutoPlay();
        if (vpGallery != null && galleryPageCallback != null) {
            vpGallery.unregisterOnPageChangeCallback(galleryPageCallback);
            galleryPageCallback = null;
        }
        if (favoriteActionHelper != null) {
            favoriteActionHelper.destroy();
            favoriteActionHelper = null;
        }
        super.onDestroyView();
    }

    private void toggleBookmark() {
        final boolean nextBookmarked = !isBookmarked;
        applyBookmarkState(nextBookmarked);

        if (favoriteActionHelper != null) {
            favoriteActionHelper.showLoveBanner(title != null ? title : "", nextBookmarked);
        }
    }

    private void applyBookmarkState(boolean bookmarked) {
        if (!isAdded()) {
            return;
        }
        isBookmarked = bookmarked;
        Destination targetDest = DestinationRepository.getInstance().getDestinationById(destinationId);
        if (targetDest != null) {
            targetDest.setBookmarked(isBookmarked);
            DestinationRepository.getInstance().toggleFavoriteRemote(requireContext(), targetDest);
        }
        SavedRepository.getInstance().setSavedByDestinationId(destinationId, isBookmarked);
        updateFavoriteIcon();

        Bundle result = new Bundle();
        result.putString(RESULT_DEST_ID, destinationId);
        result.putBoolean(RESULT_BOOKMARKED, isBookmarked);
        getParentFragmentManager().setFragmentResult(RESULT_BOOKMARK_KEY, result);
    }

    private void updateFavoriteIcon() {
        btnFavorite.setImageResource(isBookmarked ? R.drawable.ic_detail_heart_filled : R.drawable.ic_nav_saved);
        if (isBookmarked) {
            btnFavorite.setImageTintList(null);
        } else if (getContext() != null) {
            btnFavorite.setImageTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.traveller_text_dark)));
        }
    }

    private void shareDestination() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                getString(R.string.dest_share_text, title, province, String.valueOf(rating))
        );
        startActivity(Intent.createChooser(shareIntent, getString(R.string.cd_share)));
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    /** Opens the booking form (web: BookingEngineModal in destination mode). */
    private void openBooking() {
        if (remoteId <= 0) {
            return;
        }
        double entryFee = pricePerDay;
        if (entryFee <= 0 && priceLabel != null) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(priceLabel);
            if (m.find()) {
                entryFee = Double.parseDouble(m.group(1));
            }
        }
        TravellerNav.pushSignedIn(this, BookingFormFragment.forPlace(remoteId, title, entryFee, imageUrl));
    }
}
