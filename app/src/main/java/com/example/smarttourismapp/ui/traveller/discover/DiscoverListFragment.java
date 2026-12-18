package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.data.remote.TravelApi;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;

/**
 * Directory screens the web has and the app lacked: tour packages, tour guides, events,
 * local businesses and the photo/video gallery. One class, configured by {@link #ARG_KIND}.
 */
public class DiscoverListFragment extends BaseListFragment {

    public static final String KIND_TOURS = "tours";
    public static final String KIND_GUIDES = "guides";
    public static final String KIND_EVENTS = "events";
    public static final String KIND_BUSINESSES = "businesses";
    public static final String KIND_GALLERIES = "galleries";
    public static final String KIND_PROVINCES = "provinces";
    public static final String KIND_CATEGORIES = "categories";

    private static final String ARG_KIND = "kind";

    @NonNull
    public static DiscoverListFragment newInstance(@NonNull String kind) {
        Bundle args = new Bundle();
        args.putString(ARG_KIND, kind);
        DiscoverListFragment f = new DiscoverListFragment();
        f.setArguments(args);
        return f;
    }

    /** The list as a bottom-bar tab root (no back arrow). */
    @NonNull
    public static DiscoverListFragment asTab(@NonNull String kind) {
        DiscoverListFragment f = newInstance(kind);
        f.requireArguments().putBoolean(ARG_AS_TAB, true);
        return f;
    }

    private String kind() {
        return getArguments() != null ? getArguments().getString(ARG_KIND, KIND_TOURS) : KIND_TOURS;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        switch (kind()) {
            case KIND_GUIDES: return getString(R.string.dc_guides_title);
            case KIND_EVENTS: return getString(R.string.dc_events_title);
            case KIND_BUSINESSES: return getString(R.string.dc_businesses_title);
            case KIND_GALLERIES: return getString(R.string.dc_gallery_title);
            case KIND_PROVINCES: return getString(R.string.ix_provinces_title);
            case KIND_CATEGORIES: return getString(R.string.ix_categories_title);
            default: return getString(R.string.dc_tours_title);
        }
    }

    @Override
    protected boolean largeCards() {
        return true; // every directory screen shows full-width cards
    }

    @Nullable
    @Override
    protected List<String[]> filters() {
        switch (kind()) {
            case KIND_TOURS:
                return Arrays.asList(
                        new String[]{"", getString(R.string.parity_filter_all)},
                        new String[]{"rating", getString(R.string.dc_sort_top_rated)},
                        new String[]{"price-low", getString(R.string.dc_sort_price_low)},
                        new String[]{"duration", getString(R.string.dc_sort_shortest)});
            case KIND_BUSINESSES:
                return Arrays.asList(
                        new String[]{"", getString(R.string.parity_filter_all)},
                        new String[]{"rating", getString(R.string.dc_sort_top_rated)},
                        new String[]{"popular", getString(R.string.dc_sort_popular)},
                        new String[]{"name_asc", getString(R.string.dc_sort_name)});
            case KIND_GALLERIES:
                return Arrays.asList(
                        new String[]{"", getString(R.string.parity_filter_all)},
                        new String[]{"image", getString(R.string.dc_gallery_photos)},
                        new String[]{"video", getString(R.string.dc_gallery_videos)});
            default:
                return null;
        }
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        Map<String, String> q = new HashMap<>();
        q.put("page", String.valueOf(page));
        q.put("per_page", "12");
        TravelApi api = ApiClient.getTravelApi();
        boolean hasFilter = filterKey != null && !filterKey.isEmpty();
        switch (kind()) {
            case KIND_GUIDES:
                return api.getGuides(q);
            case KIND_EVENTS:
                return api.getEvents(q);
            case KIND_BUSINESSES:
                if (hasFilter) {
                    q.put("sort", filterKey);
                }
                return api.getBusinesses(q);
            case KIND_GALLERIES:
                if (hasFilter) {
                    q.put("type", filterKey);
                }
                return api.getGalleries(q);
            case KIND_PROVINCES:
                return api.getProvincesJson(); // not paginated
            case KIND_CATEGORIES:
                return api.getCategoriesJson(); // not paginated
            default:
                if (hasFilter) {
                    q.put("sort", filterKey);
                }
                return api.getTours(q);
        }
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> out = new ArrayList<>();
        String kind = kind();
        for (JsonObject o : Json.list(JsonCall.data(body), kind, "data", "items")) {
            out.add(toCard(kind, o));
        }
        return out;
    }

    private CardItem toCard(String kind, JsonObject o) {
        CardItem.Builder b = CardItem.of(Json.id(o), o);
        double rating = Json.num(o, "rating");
        String ratingText = rating > 0 ? String.format(Locale.US, "★ %.1f", rating) : "";
        switch (kind) {
            case KIND_GUIDES:
                return b.title(Json.str(o, "name"))
                        .subtitle(String.join(", ", Json.strings(o, "languages")))
                        .meta(join(ratingText, Json.str(o, "province"),
                                getString(R.string.dc_years_experience, Json.integer(o, "experience_years"))))
                        .value(Json.money(Json.num(o, "daily_rate"), "USD") + getString(R.string.bk_per_day))
                        .badge(getString(R.string.dc_verified), UiKit.Tone.SUCCESS)
                        .image(Json.str(o, "avatar"))
                        .build();
            case KIND_EVENTS:
                double price = Json.num(o, "price");
                return b.title(Json.str(o, "title"))
                        .subtitle(join(Json.str(o, "location"), Json.str(o, "province")))
                        .meta(eventDates(o))
                        .value(price > 0 ? Json.money(price, "USD") : getString(R.string.bk_free))
                        .badge(Json.str(o, "category"), UiKit.Tone.INFO)
                        .image(Json.str(o, "image_url", "image"))
                        .build();
            case KIND_BUSINESSES:
                return b.title(Json.str(o, "name"))
                        .subtitle(join(Json.str(o, "category"), Json.str(o, "province")))
                        .meta(join(ratingText, Json.integer(o, "review_count") > 0
                                ? getString(R.string.dc_reviews_count, Json.integer(o, "review_count")) : "",
                                Json.str(o, "price_range")))
                        .image(Json.str(o, "cover_image_url"))
                        .build();
            case KIND_PROVINCES: {
                // As on the website's province cards.
                String description = Json.str(o, "description");
                return b.title(Json.str(o, "name"))
                        .subtitle(Json.humanize(Json.str(o, "type")))
                        .badge(getString(R.string.ix_places_count, Json.integer(o, "places_count")),
                                UiKit.Tone.INFO)
                        .meta(description.isEmpty() ? getString(R.string.ix_no_description) : description)
                        .value(getString(R.string.ix_view_places))
                        .image(Json.str(o, "image", "image_url"))
                        .showcase(getString(R.string.ix_regional_sites), R.drawable.ic_profile_globe)
                        .build();
            }
            case KIND_CATEGORIES: {
                // Each travel style carries its own color, as on the website's category cards.
                String description = Json.str(o, "description");
                return b.title(Json.str(o, "name"))
                        .badge(getString(R.string.ix_places_count, Json.integer(o, "places_count")),
                                UiKit.Tone.INFO)
                        .meta(description.isEmpty() ? getString(R.string.ix_no_description) : description)
                        .value(getString(R.string.ix_view_places))
                        .image(Json.str(o, "image_url", "image"))
                        .accent(categoryColor(Json.str(o, "color")), R.drawable.ic_tag)
                        .showcase(getString(R.string.ix_explore_category), R.drawable.ic_tag)
                        .build();
            }
            case KIND_GALLERIES: {
                boolean video = "video".equalsIgnoreCase(Json.str(o, "type", "media_type"));
                return b.title(Json.str(o, "title"))
                        .subtitle(Json.str(o, "place", "category"))
                        .meta(galleryStats(requireContext(), o))
                        .badge(video ? getString(R.string.dc_gallery_video_badge) : "", UiKit.Tone.INFO)
                        .image(galleryThumb(o))
                        .video(video)
                        .build();
            }
            default:
                return b.title(Json.str(o, "title"))
                        .subtitle(join(Json.str(o, "destination", "province"), Json.str(o, "duration")))
                        .meta(join(ratingText, Json.str(o, "groupSize", "group_size")))
                        .value(Json.money(Json.num(o, "price"), Json.str(o, "currency")))
                        .badge(Json.str(o, "badge", "category"), UiKit.Tone.INFO)
                        .image(Json.str(o, "image", "image_url"))
                        .build();
        }
    }

    @NonNull
    public static String eventDates(@NonNull JsonObject o) {
        String start = Json.date(Json.str(o, "start_date"));
        String end = Json.date(Json.str(o, "end_date"));
        String time = Json.str(o, "start_time");
        String dates = end.isEmpty() || end.equals(start) ? start : start + " – " + end;
        return time.isEmpty() ? dates : dates + " • " + (time.length() >= 5 ? time.substring(0, 5) : time);
    }

    /**
     * Likes, comments and views with the app's line icons (a filled red heart when the traveller
     * liked it), instead of emoji that render differently on every phone.
     */
    @NonNull
    private static CharSequence galleryStats(@NonNull Context c, @NonNull JsonObject o) {
        return galleryStatsLine(c, Json.bool(o, "is_liked") || Json.bool(o, "liked"),
                Json.integer(o, "likes_count", "likes"), Json.integer(o, "comments_count", "comment_count"),
                Json.integer(o, "views_count", "views"));
    }

    /** Shared with the gallery detail screen. */
    @NonNull
    static CharSequence galleryStatsLine(@NonNull Context c, boolean liked, int likes, int comments, int views) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        appendStat(c, out, liked ? R.drawable.ic_saved_heart_filled : R.drawable.ic_saved_heart_outline,
                liked ? R.color.app_danger : R.color.traveller_text_hint, likes);
        appendStat(c, out, R.drawable.ic_chat_message_square, R.color.traveller_text_hint, comments);
        appendStat(c, out, R.drawable.ic_eye, R.color.traveller_text_hint, views);
        return out;
    }

    private static void appendStat(@NonNull Context c, @NonNull SpannableStringBuilder out,
                                   @DrawableRes int icon, @ColorRes int tint, int count) {
        Drawable d = ContextCompat.getDrawable(c, icon);
        if (d == null) {
            return;
        }
        if (out.length() > 0) {
            out.append("    ");
        }
        d = d.mutate();
        d.setTint(ContextCompat.getColor(c, tint));
        int size = UiKit.dp(c, 14);
        d.setBounds(0, 0, size, size);
        int start = out.length();
        out.append('\u2009');
        int align = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? ImageSpan.ALIGN_CENTER : ImageSpan.ALIGN_BASELINE;
        out.setSpan(new ImageSpan(d, align), start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        out.append(' ').append(NumberFormat.getIntegerInstance().format(count));
    }

    /** Returns the image URL, or for videos the poster/thumbnail falling back to the video URL. */
    @Nullable
    static String galleryThumb(@NonNull JsonObject o) {
        String url = Json.str(o, "url", "media_url");
        boolean video = "video".equalsIgnoreCase(Json.str(o, "type", "media_type"));
        if (!video) {
            return url;
        }
        String thumb = Json.str(o, "thumbnail", "thumbnail_url", "poster");
        if (!thumb.isEmpty()) {
            return thumb;
        }
        if (!url.isEmpty()) {
            return url;
        }
        String stream = Json.str(o, "stream_url");
        return stream.isEmpty() ? null : stream;
    }

    @NonNull
    public static String join(@NonNull String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(" • ");
                }
                sb.append(p);
            }
        }
        return sb.toString();
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.dc_empty);
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        switch (kind()) {
            case KIND_GUIDES:
                TravellerNav.push(this, GuideDetailFragment.newInstance(item.id));
                break;
            case KIND_EVENTS:
                TravellerNav.push(this, EventDetailFragment.newInstance(item.id));
                break;
            case KIND_BUSINESSES:
                TravellerNav.push(this, BusinessDetailFragment.newInstance(item.id));
                break;
            case KIND_GALLERIES:
                TravellerNav.push(this, GalleryDetailFragment.newInstance(item.id));
                break;
            case KIND_PROVINCES:
                TravellerNav.push(this, PlaceGroupDetailFragment.province(item.id));
                break;
            case KIND_CATEGORIES:
                TravellerNav.push(this, PlaceGroupDetailFragment.category(item.id));
                break;
            default:
                TravellerNav.push(this, TourDetailFragment.newInstance(item.id));
                break;
        }
    }

    /** The website's fallback when a category has no usable color (its navy). */
    static final int DEFAULT_CATEGORY_COLOR = 0xFF002D62;

    /**
     * A category's CSS hex color as an Android color: #RGB, #RGBA, #RRGGBB or #RRGGBBAA (CSS puts
     * alpha last). Anything else gives {@link #DEFAULT_CATEGORY_COLOR}, like the website.
     */
    static int categoryColor(@Nullable String css) {
        String hex = css == null ? "" : css.trim();
        if (!hex.matches("#[0-9A-Fa-f]{3,8}")) {
            return DEFAULT_CATEGORY_COLOR;
        }
        hex = hex.substring(1);
        if (hex.length() == 3 || hex.length() == 4) {
            StringBuilder full = new StringBuilder();
            for (char ch : hex.toCharArray()) {
                full.append(ch).append(ch);
            }
            hex = full.toString();
        }
        if (hex.length() == 6) {
            return 0xFF000000 | Integer.parseInt(hex, 16);
        }
        if (hex.length() == 8) {
            long rgba = Long.parseLong(hex, 16);
            int alpha = (int) (rgba & 0xFF);
            return (alpha << 24) | (int) (rgba >>> 8);
        }
        return DEFAULT_CATEGORY_COLOR;
    }
}
