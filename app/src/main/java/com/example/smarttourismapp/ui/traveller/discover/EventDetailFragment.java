package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.content.Intent;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.List;

import retrofit2.Call;

/** Festival/event details with map and share actions. */
public class EventDetailFragment extends JsonDetailFragment {

    @NonNull
    public static EventDetailFragment newInstance(long id) {
        EventDetailFragment f = new EventDetailFragment();
        f.setArguments(idArgs(id));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.dc_event_detail_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getEvent(argId());
    }

    @Override
    protected void render(@NonNull JsonObject e) {
        Context c = requireContext();
        String title = Json.str(e, "title");
        setHeaderSubtitle(title);
        content.addView(UiKit.heroImage(c, Json.str(e, "image_url", "image"), 200));

        LinearLayout main = UiKit.card(c);
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, Json.str(e, "category"), UiKit.Tone.INFO);
        String status = Json.str(e, "status");
        UiKit.addPill(pills, Json.humanize(status), UiKit.toneFor(status));
        if (Json.bool(e, "featured")) {
            UiKit.addPill(pills, getString(R.string.dc_featured), UiKit.Tone.SUCCESS);
        }
        main.addView(pills);
        main.addView(UiKit.title(c, title));
        UiKit.addInfo(main, getString(R.string.dc_when), DiscoverListFragment.eventDates(e));
        String location = Json.str(e, "location");
        UiKit.addInfo(main, getString(R.string.dc_where), DiscoverListFragment.join(location, Json.str(e, "place")));
        UiKit.addInfo(main, getString(R.string.dc_province), Json.str(e, "province"));
        UiKit.addInfo(main, getString(R.string.dc_organizer), Json.str(e, "organizer"));
        double price = Json.num(e, "price");
        UiKit.addInfo(main, getString(R.string.dc_entry), price > 0 ? Json.money(price, "USD") : getString(R.string.bk_free));
        int attendees = Json.integer(e, "attendees_count");
        if (attendees > 0) {
            UiKit.addInfo(main, getString(R.string.dc_attendees), String.valueOf(attendees));
        }
        String description = Json.str(e, "description");
        if (!description.isEmpty()) {
            main.addView(UiKit.divider(c));
            main.addView(UiKit.body(c, description));
        }
        List<String> tags = Json.strings(e, "tags");
        if (!tags.isEmpty()) {
            LinearLayout tagRow = UiKit.pillRow(c);
            for (int i = 0; i < Math.min(4, tags.size()); i++) {
                UiKit.addPill(tagRow, "#" + tags.get(i), UiKit.Tone.NEUTRAL);
            }
            main.addView(tagRow);
        }
        content.addView(main);

        String mapLabel = location.isEmpty() ? title : location;
        JsonObject place = Json.obj(e, "place_detail");
        setPrimary(getString(R.string.dc_open_map), v -> openExternal(mapUri(
                Json.num(place, "latitude"), Json.num(place, "longitude"), mapLabel)));
        setSecondary(getString(R.string.dc_share), v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, title + "\n" + DiscoverListFragment.eventDates(e)
                    + (location.isEmpty() ? "" : "\n" + location));
            startActivity(Intent.createChooser(share, getString(R.string.dc_share)));
        });
    }
}
