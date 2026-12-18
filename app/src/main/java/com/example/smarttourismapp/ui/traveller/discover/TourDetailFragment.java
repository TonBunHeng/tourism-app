package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.content.Intent;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.booking.BookingFormFragment;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/** Tour package details with highlights, day-by-day itinerary and booking. */
public class TourDetailFragment extends JsonDetailFragment {

    @NonNull
    public static TourDetailFragment newInstance(long id) {
        TourDetailFragment f = new TourDetailFragment();
        f.setArguments(idArgs(id));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.dc_tour_detail_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getTour(argId());
    }

    @Override
    protected void render(@NonNull JsonObject t) {
        Context c = requireContext();
        setHeaderSubtitle(Json.str(t, "title"));
        content.addView(UiKit.heroImage(c, Json.str(t, "image", "image_url"), 200));

        LinearLayout main = UiKit.card(c);
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, Json.str(t, "badge"), UiKit.Tone.INFO);
        UiKit.addPill(pills, Json.str(t, "category"), UiKit.Tone.NEUTRAL);
        main.addView(pills);
        main.addView(UiKit.title(c, Json.str(t, "title")));
        double rating = Json.num(t, "rating");
        if (rating > 0) {
            main.addView(UiKit.caption(c, String.format(Locale.US, "★ %.1f", rating) + " • "
                    + getString(R.string.dc_reviews_count, Json.integer(t, "reviewsCount", "reviews_count"))));
        }
        UiKit.addInfo(main, getString(R.string.dc_destination), Json.str(t, "destination", "province"));
        UiKit.addInfo(main, getString(R.string.dc_duration), Json.str(t, "duration"));
        UiKit.addInfo(main, getString(R.string.dc_group_size), Json.str(t, "groupSize", "group_size"));
        UiKit.addInfo(main, getString(R.string.dc_difficulty), Json.str(t, "difficulty"));
        UiKit.addInfo(main, getString(R.string.dc_price_from), Json.money(Json.num(t, "price"), Json.str(t, "currency"))
                + getString(R.string.bk_per_guest));
        String description = Json.str(t, "description");
        if (!description.isEmpty()) {
            main.addView(UiKit.divider(c));
            main.addView(UiKit.body(c, description));
        }
        content.addView(main);

        addBullets(c, getString(R.string.dc_highlights), Json.strings(t, "highlights"));
        addItinerary(c, t);
        addBullets(c, getString(R.string.dc_included), Json.strings(t, "included"));

        setPrimary(getString(R.string.dc_book_tour), v ->
                TravellerNav.pushSignedIn(this, BookingFormFragment.forTour(t)));
        // Same two-button bar as the Event page: Share beside the main action.
        setSecondary(getString(R.string.dc_share), v -> {
            StringBuilder text = new StringBuilder(Json.str(t, "title"));
            for (String line : new String[]{
                    Json.str(t, "destination", "province"),
                    Json.str(t, "duration"),
                    Json.num(t, "price") > 0 ? Json.money(Json.num(t, "price"), Json.str(t, "currency")) : ""}) {
                if (!line.isEmpty()) {
                    text.append('\n').append(line);
                }
            }
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, text.toString());
            startActivity(Intent.createChooser(share, getString(R.string.dc_share)));
        });
    }

    private void addBullets(Context c, String title, List<String> items) {
        if (items.isEmpty()) {
            return;
        }
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, title));
        for (String item : items) {
            card.addView(UiKit.body(c, "•  " + item));
        }
        content.addView(card);
    }

    private void addItinerary(Context c, JsonObject t) {
        List<JsonObject> days = Json.list(t, "itinerary");
        List<String> plain = days.isEmpty() ? Json.strings(t, "itinerary") : null;
        if (days.isEmpty() && (plain == null || plain.isEmpty())) {
            return;
        }
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(R.string.dc_itinerary)));
        if (!days.isEmpty()) {
            int index = 1;
            for (JsonObject day : days) {
                String label = Json.str(day, "day");
                String heading = Json.str(day, "title", "name");
                card.addView(UiKit.text(c, (label.isEmpty() ? getString(R.string.dc_day_number, index) : label)
                        + (heading.isEmpty() ? "" : " — " + heading), 13.5f, R.color.traveller_text_dark, true));
                String desc = Json.str(day, "description", "activity", "details");
                if (!desc.isEmpty()) {
                    card.addView(UiKit.body(c, desc));
                }
                index++;
            }
        } else {
            for (int i = 0; i < plain.size(); i++) {
                card.addView(UiKit.body(c, getString(R.string.dc_day_number, i + 1) + ": " + plain.get(i)));
            }
        }
        content.addView(card);
    }
}
