package com.example.smarttourismapp.ui.traveller;

import android.content.Intent;
import android.os.Bundle;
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
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.model.DestinationDetailData;
import com.example.smarttourismapp.ui.adapters.DetailGalleryAdapter;
import com.google.android.material.chip.ChipGroup;

import java.util.List;
import java.util.Locale;

public class TravellerDestinationDetailFragment extends Fragment {

    public static final String RESULT_BOOKMARK_KEY = "destination_bookmark_changed";
    public static final String RESULT_DEST_ID = "result_dest_id";
    public static final String RESULT_BOOKMARKED = "result_bookmarked";

    private static final String ARG_ID = "arg_id";
    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_PROVINCE = "arg_province";
    private static final String ARG_CATEGORY = "arg_category";
    private static final String ARG_RATING = "arg_rating";
    private static final String ARG_REVIEWS = "arg_reviews";
    private static final String ARG_PRICE = "arg_price";
    private static final String ARG_IMAGE = "arg_image";
    private static final String ARG_BOOKMARKED = "arg_bookmarked";

    private String destinationId;
    private String title;
    private String province;
    private String category;
    private double rating;
    private String reviewCount;
    private int pricePerDay;
    @DrawableRes
    private int imageResId;
    private boolean isBookmarked;

    private ImageButton btnFavorite;
    private LinearLayout layoutDots;

    public TravellerDestinationDetailFragment() {
    }

    public static TravellerDestinationDetailFragment newInstance(@NonNull Destination destination) {
        TravellerDestinationDetailFragment fragment = new TravellerDestinationDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, destination.getId());
        args.putString(ARG_TITLE, destination.getTitle());
        args.putString(ARG_PROVINCE, destination.getProvince());
        args.putString(ARG_CATEGORY, destination.getCategory());
        args.putDouble(ARG_RATING, destination.getRating());
        args.putString(ARG_REVIEWS, destination.getReviewCount());
        args.putInt(ARG_PRICE, destination.getPricePerDay());
        args.putInt(ARG_IMAGE, destination.getImageResId());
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
        TextView tvHeaderTitle = view.findViewById(R.id.tvHeaderTitle);
        btnFavorite = view.findViewById(R.id.btnFavorite);
        ImageButton btnShare = view.findViewById(R.id.btnShare);

        ViewPager2 vpGallery = view.findViewById(R.id.vpGallery);
        layoutDots = view.findViewById(R.id.layoutDots);
        TextView tvShortLocation = view.findViewById(R.id.tvShortLocation);
        TextView tvDetailTitle = view.findViewById(R.id.tvDetailTitle);
        TextView tvDetailRating = view.findViewById(R.id.tvDetailRating);
        TextView tvDetailReviews = view.findViewById(R.id.tvDetailReviews);
        TextView tvTagline = view.findViewById(R.id.tvTagline);
        ChipGroup chipGroupDetailTags = view.findViewById(R.id.chipGroupDetailTags);
        TextView tvAboutDescription = view.findViewById(R.id.tvAboutDescription);
        LinearLayout llHighlights = view.findViewById(R.id.llHighlights);
        TextView btnViewOnMap = view.findViewById(R.id.btnViewOnMap);
        TextView btnBookPackage = view.findViewById(R.id.btnBookPackage);

        DestinationDetailData detailData = DestinationDetailData.forDestination(
                destinationId,
                title,
                province,
                category,
                imageResId
        );

        tvHeaderTitle.setText(title);
        tvDetailTitle.setText(title);
        tvShortLocation.setText(detailData.getShortLocation());
        tvDetailRating.setText(String.format(Locale.US, "%.1f", rating));
        tvDetailReviews.setText(getString(R.string.detail_reviews_format, reviewCount));
        tvTagline.setText(detailData.getTagline());
        tvAboutDescription.setText(detailData.getAboutDescription());
        btnBookPackage.setText(getString(R.string.detail_book_package_format, pricePerDay));
        updateFavoriteIcon();

        // Gallery ViewPager2 + 3-dot indicator
        List<Integer> galleryImages = detailData.getGalleryImages();
        vpGallery.setAdapter(new DetailGalleryAdapter(galleryImages));
        setupCarouselDots(galleryImages.size(), 0);
        vpGallery.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                setupCarouselDots(galleryImages.size(), position);
            }
        });

        // Soft blue tag pills
        bindDetailTags(chipGroupDetailTags, detailData.getTags());

        // 4-column highlights row
        bindHighlights(llHighlights, detailData.getHighlights());

        // Header actions
        btnBack.setOnClickListener(v -> navigateBack());
        btnFavorite.setOnClickListener(v -> toggleBookmark());
        btnShare.setOnClickListener(v -> shareDestination());

        // Bottom CTA actions
        btnViewOnMap.setOnClickListener(v ->
                showToast("Showing " + title + " on Cambodia Map")
        );
        btnBookPackage.setOnClickListener(v ->
                showToast("Booking " + title + " ($" + pricePerDay + "/day)")
        );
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
            title = args.getString(ARG_TITLE, "Koh Rong Island");
            province = args.getString(ARG_PROVINCE, "Preah Sihanouk Province");
            category = args.getString(ARG_CATEGORY, "Beaches");
            rating = args.getDouble(ARG_RATING, 4.8);
            reviewCount = args.getString(ARG_REVIEWS, "2.5k");
            pricePerDay = args.getInt(ARG_PRICE, 45);
            imageResId = args.getInt(ARG_IMAGE, R.drawable.img_koh_rong);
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
            column.setOnClickListener(v -> showToast(item.getLabel() + " at " + title));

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

    private void toggleBookmark() {
        isBookmarked = !isBookmarked;
        for (Destination destination : DestinationRepository.getInstance().getDestinations()) {
            if (destination.getId().equals(destinationId)) {
                destination.setBookmarked(isBookmarked);
                break;
            }
        }
        SavedRepository.getInstance().setSavedByDestinationId(destinationId, isBookmarked);
        updateFavoriteIcon();

        Bundle result = new Bundle();
        result.putString(RESULT_DEST_ID, destinationId);
        result.putBoolean(RESULT_BOOKMARKED, isBookmarked);
        getParentFragmentManager().setFragmentResult(RESULT_BOOKMARK_KEY, result);

        showToast(isBookmarked ? "Saved " + title : "Removed " + title + " from saved");
    }

    private void updateFavoriteIcon() {
        btnFavorite.setImageResource(isBookmarked ? R.drawable.ic_detail_heart_filled : R.drawable.ic_nav_saved);
    }

    private void shareDestination() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                "Check out " + title + " in " + province + " (" + rating + "★) — from $" + pricePerDay + "/day on Smart Tourism Cambodia!"
        );
        startActivity(Intent.createChooser(shareIntent, getString(R.string.cd_share)));
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
