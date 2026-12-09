package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/**
 * Province ({@code GET travel/provinces/{id}}) or category ({@code GET travel/categories/{id}})
 * page: facts, its destinations and, for provinces, upcoming events.
 */
public class PlaceGroupDetailFragment extends JsonDetailFragment {

    private static final String ARG_GROUP = "group";
    private static final String GROUP_PROVINCE = "province";
    private static final String GROUP_CATEGORY = "category";

    @NonNull
    public static PlaceGroupDetailFragment province(long id) {
        return create(id, GROUP_PROVINCE);
    }

    @NonNull
    public static PlaceGroupDetailFragment category(long id) {
        return create(id, GROUP_CATEGORY);
    }

    private static PlaceGroupDetailFragment create(long id, String group) {
        Bundle args = idArgs(id);
        args.putString(ARG_GROUP, group);
        PlaceGroupDetailFragment f = new PlaceGroupDetailFragment();
        f.setArguments(args);
        return f;
    }

    private boolean isProvince() {
        return getArguments() == null || GROUP_PROVINCE.equals(getArguments().getString(ARG_GROUP));
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(isProvince() ? R.string.ix_province_title : R.string.ix_category_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return isProvince()
                ? ApiClient.getTravelApi().getProvince(argId())
                : ApiClient.getTravelApi().getCategory(argId());
    }

    @Override
    protected void render(@NonNull JsonObject g) {
        Context c = requireContext();
        String name = Json.str(g, "name");
        setHeaderSubtitle(name);

        LinearLayout main = UiKit.card(c);
        main.addView(UiKit.title(c, name));
        String description = Json.str(g, "description");
        if (!description.isEmpty()) {
            main.addView(UiKit.body(c, description));
        }
        double rating = Json.num(g, "rating");
        if (rating > 0) {
            UiKit.addInfo(main, getString(R.string.ix_rating), String.format(Locale.US, "★ %.1f", rating));
        }
        UiKit.addInfo(main, getString(R.string.ix_places), String.valueOf(Json.integer(g, "places_count")));
        if (isProvince()) {
            UiKit.addInfo(main, getString(R.string.ix_type), Json.humanize(Json.str(g, "type")));
            UiKit.addInfo(main, getString(R.string.ix_population), Json.str(g, "population"));
            UiKit.addInfo(main, getString(R.string.ix_area), Json.str(g, "area"));
            int districts = Json.integer(g, "districts_count");
            if (districts > 0) {
                UiKit.addInfo(main, getString(R.string.ix_districts), String.valueOf(districts));
            }
        }
        content.addView(main);

        List<JsonObject> places = Json.list(g, "places");
        LinearLayout placesCard = UiKit.card(c);
        placesCard.addView(UiKit.sectionTitle(c, getString(R.string.ix_places_in, name)));
        if (places.isEmpty()) {
            placesCard.addView(UiKit.body(c, getString(R.string.ix_no_places)));
        }
        for (JsonObject place : places) {
            placesCard.addView(PlaceLinks.row(this, place));
        }
        content.addView(placesCard);

        if (isProvince()) {
            List<JsonObject> events = Json.list(g, "events");
            if (!events.isEmpty()) {
                LinearLayout eventsCard = UiKit.card(c);
                eventsCard.addView(UiKit.sectionTitle(c, getString(R.string.dc_events_title)));
                for (int i = 0; i < events.size(); i++) {
                    JsonObject e = events.get(i);
                    if (i > 0) {
                        eventsCard.addView(UiKit.divider(c));
                    }
                    TextView title = UiKit.text(c, Json.str(e, "title"), 14f, R.color.traveller_text_dark, true);
                    eventsCard.addView(title);
                    eventsCard.addView(UiKit.caption(c, DiscoverListFragment.eventDates(e)));
                    long eventId = Json.id(e);
                    title.setOnClickListener(v -> TravellerNav.push(this, EventDetailFragment.newInstance(eventId)));
                }
                content.addView(eventsCard);
            }
        }
    }
}
