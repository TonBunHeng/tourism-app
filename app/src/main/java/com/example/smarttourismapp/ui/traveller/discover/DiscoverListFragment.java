package com.example.smarttourismapp.ui.traveller.discover;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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

    @Nullable
    @Override
    protected String screenSubtitle() {
        switch (kind()) {
            case KIND_GUIDES: return getString(R.string.dc_guides_subtitle);
            case KIND_EVENTS: return getString(R.string.dc_events_subtitle);
            case KIND_BUSINESSES: return getString(R.string.dc_businesses_subtitle);
            case KIND_GALLERIES: return getString(R.string.dc_gallery_subtitle);
            case KIND_PROVINCES: return getString(R.string.ix_provinces_subtitle);
            case KIND_CATEGORIES: return getString(R.string.ix_categories_subtitle);
            default: return getString(R.string.dc_tours_subtitle);
        }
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
            case KIND_PROVINCES:
                return b.title(Json.str(o, "name"))
                        .subtitle(Json.humanize(Json.str(o, "type")))
                        .meta(join(ratingText,
                                getString(R.string.ix_places_count, Json.integer(o, "places_count")),
                                getString(R.string.ix_events_count, Json.integer(o, "events_count"))))
                        .noImage()
                        .build();
            case KIND_CATEGORIES:
                return b.title(Json.str(o, "name"))
                        .subtitle(Json.str(o, "description"))
                        .meta(getString(R.string.ix_places_count, Json.integer(o, "places_count")))
                        .noImage()
                        .build();
            case KIND_GALLERIES:
                return b.title(Json.str(o, "title"))
                        .subtitle(Json.str(o, "place", "category"))
                        .meta(getString(R.string.dc_gallery_stats, Json.integer(o, "likes_count", "likes"),
                                Json.integer(o, "comments_count"), Json.integer(o, "views_count", "views")))
                        .badge("video".equalsIgnoreCase(Json.str(o, "type", "media_type"))
                                ? getString(R.string.dc_gallery_video_badge) : "", UiKit.Tone.INFO)
                        .image(galleryThumb(o))
                        .build();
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
}
