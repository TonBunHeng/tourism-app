package com.example.smarttourismapp.ui.traveller.trips;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import retrofit2.Call;

/**
 * One trip with its day-by-day itinerary: add, reorder and remove stops, edit, duplicate
 * or delete the trip (web: Trips page).
 */
public class TripDetailFragment extends JsonDetailFragment {

    private JsonObject trip;
    /** Stops grouped by day, each day sorted by sort_order. */
    private final Map<Integer, List<JsonObject>> days = new TreeMap<>();
    private boolean working;

    @NonNull
    public static TripDetailFragment newInstance(long id) {
        TripDetailFragment f = new TripDetailFragment();
        f.setArguments(idArgs(id));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.tp_detail_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getTrip(argId());
    }

    @Override
    protected void render(@NonNull JsonObject t) {
        trip = t;
        Context c = requireContext();
        setHeaderSubtitle(Json.str(t, "title"));
        setHeaderAction(getString(R.string.tp_edit), v -> TravellerNav.push(this, TripFormFragment.edit(t)));

        LinearLayout main = UiKit.card(c);
        String status = Json.str(t, "status");
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, TripUi.statusLabel(c, status), UiKit.toneFor(status));
        main.addView(pills);
        main.addView(UiKit.title(c, Json.str(t, "title")));
        main.addView(UiKit.caption(c, TripUi.dateRange(c, t)));
        main.addView(UiKit.caption(c, TripUi.summary(c, t)));
        double budget = Json.num(t, "budget");
        double planned = plannedCost(t);
        if (budget > 0) {
            UiKit.addInfo(main, getString(R.string.tp_budget), Json.money(budget, Json.str(t, "currency")));
        }
        if (planned > 0) {
            UiKit.addInfo(main, getString(R.string.tp_planned_cost), Json.money(planned, Json.str(t, "currency")));
        }
        String notes = Json.str(t, "notes");
        if (!notes.isEmpty()) {
            main.addView(UiKit.divider(c));
            main.addView(UiKit.body(c, notes));
        }
        content.addView(main);

        groupStops(t);
        if (days.isEmpty()) {
            LinearLayout empty = UiKit.card(c);
            empty.addView(UiKit.sectionTitle(c, getString(R.string.tp_itinerary)));
            empty.addView(UiKit.body(c, getString(R.string.tp_itinerary_empty)));
            content.addView(empty);
        }
        for (Map.Entry<Integer, List<JsonObject>> day : days.entrySet()) {
            content.addView(dayCard(c, day.getKey(), day.getValue()));
        }

        MaterialButton duplicate = UiKit.button(c, getString(R.string.tp_duplicate), false);
        duplicate.setOnClickListener(v -> duplicate());
        content.addView(duplicate);
        MaterialButton delete = UiKit.dangerButton(c, getString(R.string.tp_delete));
        delete.setOnClickListener(v -> Pickers.confirm(c, getString(R.string.tp_delete_title),
                getString(R.string.tp_delete_message), getString(R.string.dc_delete), true, this::deleteTrip));
        content.addView(delete);

        setPrimary(getString(R.string.tp_add_stop), v -> StopDialog.show(this, nextDay(), this::addStop));
    }

    private double plannedCost(JsonObject t) {
        double sum = 0;
        for (JsonObject s : Json.list(t, "itineraries")) {
            sum += Json.num(s, "estimated_cost");
        }
        return sum;
    }

    private void groupStops(JsonObject t) {
        days.clear();
        for (JsonObject s : Json.list(t, "itineraries")) {
            int day = Math.max(1, Json.integer(s, "day_number"));
            List<JsonObject> list = days.get(day);
            if (list == null) {
                list = new ArrayList<>();
                days.put(day, list);
            }
            list.add(s);
        }
        for (List<JsonObject> list : days.values()) {
            list.sort((a, b) -> Integer.compare(Json.integer(a, "sort_order"), Json.integer(b, "sort_order")));
        }
    }

    private int nextDay() {
        return days.isEmpty() ? 1 : ((TreeMap<Integer, List<JsonObject>>) days).lastKey();
    }

    private LinearLayout dayCard(Context c, int day, List<JsonObject> stops) {
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(R.string.dc_day_number, day)));
        for (int i = 0; i < stops.size(); i++) {
            JsonObject s = stops.get(i);
            if (i > 0) {
                card.addView(UiKit.divider(c));
            }
            String time = Json.str(s, "time_slot");
            card.addView(UiKit.text(c, (time.isEmpty() ? "" : time + "  ") + Json.str(s, "activity"),
                    14f, R.color.traveller_text_dark, true));
            JsonObject place = Json.obj(s, "place");
            int minutes = Json.integer(s, "duration_minutes");
            double cost = Json.num(s, "estimated_cost");
            String meta = join(Json.str(place, "name"),
                    minutes > 0 ? getString(R.string.dc_minutes, minutes) : "",
                    cost > 0 ? Json.money(cost, Json.str(trip, "currency")) : "");
            if (!meta.isEmpty()) {
                card.addView(UiKit.caption(c, meta));
            }
            String notes = Json.str(s, "notes");
            if (!notes.isEmpty()) {
                card.addView(UiKit.body(c, notes));
            }
            card.addView(stopActions(c, stops, i));
        }
        return card;
    }

    private LinearLayout stopActions(Context c, List<JsonObject> stops, int index) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END);
        if (index > 0) {
            row.addView(action(c, getString(R.string.tp_move_up), R.color.app_dialog_accent, v -> move(stops, index, index - 1)));
        }
        if (index < stops.size() - 1) {
            row.addView(action(c, getString(R.string.tp_move_down), R.color.app_dialog_accent, v -> move(stops, index, index + 1)));
        }
        long stopId = Json.id(stops.get(index));
        row.addView(action(c, getString(R.string.tp_remove), R.color.app_danger, v -> Pickers.confirm(c,
                getString(R.string.tp_remove_title), getString(R.string.tp_remove_message),
                getString(R.string.tp_remove), true, () -> run(ApiClient.getTravelApi().deleteItinerary(argId(), stopId), null))));
        return row;
    }

    private TextView action(Context c, String label, int colorRes, android.view.View.OnClickListener l) {
        TextView tv = UiKit.text(c, label, 12.5f, colorRes, true);
        int p = UiKit.dp(c, 8);
        tv.setPadding(p, p, p, UiKit.dp(c, 2));
        tv.setOnClickListener(l);
        return tv;
    }

    private void move(List<JsonObject> stops, int from, int to) {
        List<JsonObject> reordered = new ArrayList<>(stops);
        JsonObject moved = reordered.remove(from);
        reordered.add(to, moved);
        JsonArray items = new JsonArray();
        for (Map.Entry<Integer, List<JsonObject>> day : days.entrySet()) {
            List<JsonObject> list = day.getValue() == stops ? reordered : day.getValue();
            for (int i = 0; i < list.size(); i++) {
                JsonObject item = new JsonObject();
                item.addProperty("id", Json.id(list.get(i)));
                item.addProperty("day_number", day.getKey());
                item.addProperty("sort_order", i);
                items.add(item);
            }
        }
        JsonObject body = new JsonObject();
        body.add("items", items);
        run(ApiClient.getTravelApi().reorderItineraries(argId(), body), null);
    }

    private void addStop(@NonNull JsonObject stop) {
        int day = Json.integer(stop, "day_number");
        List<JsonObject> existing = days.get(day);
        stop.addProperty("sort_order", existing == null ? 0 : existing.size());
        run(ApiClient.getTravelApi().addItinerary(argId(), stop), getString(R.string.tp_stop_added));
    }

    private void duplicate() {
        if (working) {
            return;
        }
        working = true;
        showLoading(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().duplicateTrip(argId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                working = false;
                showLoading(false);
                ActionMessage.showSuccess(TripDetailFragment.this, getString(R.string.tp_duplicated));
                long copyId = Json.id(JsonCall.dataObject(body));
                if (copyId > 0) {
                    TravellerNav.replaceCurrent(TripDetailFragment.this, newInstance(copyId));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                working = false;
                showLoading(false);
                ActionMessage.showError(TripDetailFragment.this, message);
            }
        });
    }

    private void deleteTrip() {
        if (working) {
            return;
        }
        working = true;
        showLoading(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().deleteTrip(argId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                working = false;
                showLoading(false);
                ActionMessage.showSuccess(TripDetailFragment.this, getString(R.string.tp_deleted));
                goBack();
            }

            @Override
            public void onError(@NonNull String message) {
                working = false;
                showLoading(false);
                ActionMessage.showError(TripDetailFragment.this, message);
            }
        });
    }

    /** Runs a change and reloads the trip; shows {@code success} when given. */
    private void run(Call<JsonObject> call, String success) {
        if (working) {
            return;
        }
        working = true;
        showLoading(true);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                working = false;
                if (success != null) {
                    ActionMessage.showSuccess(TripDetailFragment.this, success);
                }
                load();
            }

            @Override
            public void onError(@NonNull String message) {
                working = false;
                showLoading(false);
                ActionMessage.showError(TripDetailFragment.this, message);
            }
        });
    }

    private static String join(String... parts) {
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
}
