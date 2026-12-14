package com.example.smarttourismapp.ui.traveller.trips;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

    @Override
    protected void render(@NonNull JsonObject t) {
        trip = t;
        Context c = requireContext();
        setHeaderSubtitle(null);
        setHeaderAction(getString(R.string.tp_edit), v -> TravellerNav.push(this, TripFormFragment.edit(t)));
        String currency = Json.str(t, "currency");

        String cover = TripCovers.coverFor(t);
        boolean hasCover = !cover.isEmpty();
        if (hasCover) {
            content.addView(UiKit.heroImage(c, cover, 170));
        }
        groupStops(t);
        content.addView(summaryCard(c, t, hasCover));

        double budget = Json.num(t, "budget");
        double planned = plannedCost(t);
        if (budget > 0 || planned > 0) {
            content.addView(UiKit.groupLabel(c, getString(R.string.tp_budget), true));
            content.addView(budgetCard(c, budget, planned, currency));
        }

        String notes = Json.str(t, "notes");
        if (!notes.isEmpty()) {
            content.addView(UiKit.groupLabel(c, getString(R.string.tp_field_notes), true));
            LinearLayout card = UiKit.groupCard(c);
            int pad = UiKit.dp(c, 16);
            card.setPadding(pad, UiKit.dp(c, 14), pad, UiKit.dp(c, 14));
            TextView body = UiKit.text(c, notes, 14f, R.color.traveller_text_dark, false);
            body.setLineSpacing(0, 1.15f);
            card.addView(body);
            content.addView(card);
        }

        content.addView(UiKit.groupLabel(c, getString(R.string.tp_itinerary), true));
        if (days.isEmpty()) {
            content.addView(emptyItinerary(c));
        }
        boolean firstDay = true;
        for (Map.Entry<Integer, List<JsonObject>> day : days.entrySet()) {
            content.addView(dayHeader(c, t, day.getKey(), day.getValue().size(), firstDay));
            content.addView(dayCard(c, day.getValue(), currency));
            firstDay = false;
        }

        content.addView(UiKit.groupLabel(c, getString(R.string.ix_trip_manage), true));
        LinearLayout manage = UiKit.groupCard(c);
        LinearLayout dup = UiKit.iconRow(c, R.drawable.ic_chat_copy, getString(R.string.tp_duplicate),
                getString(R.string.ix_trip_duplicate_sub), false);
        dup.addView(UiKit.chevron(c));
        UiKit.makeTappable(dup, v -> duplicate());
        manage.addView(dup);
        manage.addView(UiKit.groupDivider(c));
        LinearLayout del = UiKit.iconRow(c, R.drawable.ic_chat_trash, getString(R.string.tp_delete),
                getString(R.string.tp_delete_message), true);
        ((TextView) ((LinearLayout) del.getChildAt(1)).getChildAt(0))
                .setTextColor(ContextCompat.getColor(c, R.color.app_danger));
        del.addView(UiKit.chevron(c));
        UiKit.makeTappable(del, v -> Pickers.confirm(c, getString(R.string.tp_delete_title),
                getString(R.string.tp_delete_message), getString(R.string.dc_delete), true, this::deleteTrip));
        manage.addView(del);
        content.addView(manage);

        setPrimary(getString(R.string.tp_add_stop), v -> StopDialog.show(this, nextDay(), this::addStop));
    }

    /** Status, name, where and when, then days / stops / travellers as tiles. */
    private View summaryCard(Context c, JsonObject t, boolean overCover) {
        LinearLayout card = UiKit.card(c);
        LinearLayout.LayoutParams clp = (LinearLayout.LayoutParams) card.getLayoutParams();
        clp.bottomMargin = 0;
        if (overCover) {
            clp.topMargin = -UiKit.dp(c, 44);
            clp.setMarginStart(UiKit.dp(c, 10));
            clp.setMarginEnd(UiKit.dp(c, 10));
            card.setElevation(UiKit.dp(c, 3));
        }
        int pad = UiKit.dp(c, 18);
        card.setPadding(pad, pad, pad, pad);

        String status = Json.str(t, "status");
        if (!status.isEmpty()) {
            LinearLayout pills = UiKit.pillRow(c);
            UiKit.addPill(pills, TripUi.statusLabel(c, status), UiKit.toneFor(status));
            card.addView(pills);
        }
        TextView title = UiKit.text(c, Json.str(t, "title"), 20f, R.color.traveller_text_dark, true);
        title.setPadding(0, UiKit.dp(c, status.isEmpty() ? 0 : 8), 0, 0);
        card.addView(title);
        String destination = Json.str(t, "destination");
        if (!destination.isEmpty()) {
            card.addView(iconText(c, R.drawable.ic_location_pin, destination));
        }
        String dates = TripUi.formatDates(c, Json.date(Json.str(t, "start_date")), Json.date(Json.str(t, "end_date")));
        if (!dates.isEmpty()) {
            card.addView(iconText(c, R.drawable.ic_calendar, dates));
        }

        LinearLayout stats = new LinearLayout(c);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 14));
        int sp = UiKit.dp(c, 12);
        stats.setPadding(sp, sp, sp, sp);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = UiKit.dp(c, 16);
        stats.setLayoutParams(slp);
        int stopCount = 0;
        for (List<JsonObject> l : days.values()) {
            stopCount += l.size();
        }
        // A trip without dates reports 1 day; its stops may still run over several.
        addStat(stats, Math.max(Math.max(1, Json.integer(t, "duration_days")), nextDay()), getString(R.string.ix_trip_days));
        addStat(stats, stopCount, getString(R.string.ix_trip_stops));
        addStat(stats, Math.max(1, Json.integer(t, "travelers")), getString(R.string.ix_trip_travellers));
        card.addView(stats);
        return card;
    }

    private void addStat(LinearLayout row, int value, String label) {
        Context c = row.getContext();
        LinearLayout tile = new LinearLayout(c);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView v = UiKit.text(c, String.format(Locale.getDefault(), "%d", value), 18f, R.color.traveller_navy, true);
        v.setGravity(Gravity.CENTER);
        tile.addView(v);
        TextView l = UiKit.text(c, label, 11.5f, R.color.traveller_text_hint, false);
        l.setGravity(Gravity.CENTER);
        tile.addView(l);
        tile.setContentDescription(value + " " + label);
        row.addView(tile, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private View iconText(Context c, int icon, CharSequence text) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(c, 6), 0, 0);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_hint)));
        row.addView(iv, new LinearLayout.LayoutParams(UiKit.dp(c, 15), UiKit.dp(c, 15)));
        TextView tv = UiKit.text(c, text, 13.5f, R.color.traveller_text_hint, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(UiKit.dp(c, 6));
        row.addView(tv, lp);
        return row;
    }

    /** Planned spending against the budget, with a bar that turns red past it. */
    private View budgetCard(Context c, double budget, double planned, String currency) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 16);
        card.setPadding(pad, UiKit.dp(c, 14), pad, UiKit.dp(c, 16));
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.addView(money(c, getString(R.string.tp_planned_cost), Json.money(planned, currency), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (budget > 0) {
            row.addView(money(c, getString(R.string.tp_budget), Json.money(budget, currency), true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        card.addView(row);
        if (budget > 0) {
            boolean over = planned > budget;
            LinearLayout track = new LinearLayout(c);
            track.setOrientation(LinearLayout.HORIZONTAL);
            track.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 4));
            track.setWeightSum(1000);
            int filled = (int) Math.round(Math.min(1, planned / budget) * 1000);
            if (filled > 0) {
                View fill = new View(c);
                fill.setBackground(UiKit.rounded(c, over ? R.color.app_danger : R.color.traveller_navy, 4));
                track.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, filled));
            }
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 8));
            tlp.topMargin = UiKit.dp(c, 14);
            card.addView(track, tlp);
            String caption = over
                    ? getString(R.string.ix_trip_over, Json.money(planned - budget, currency))
                    : getString(R.string.ix_trip_left, Json.money(budget - planned, currency));
            TextView cap = UiKit.text(c, caption, 12.5f, over ? R.color.app_danger : R.color.traveller_text_hint, over);
            cap.setPadding(0, UiKit.dp(c, 8), 0, 0);
            card.addView(cap);
        }
        return card;
    }

    private View money(Context c, String label, String value, boolean end) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(end ? Gravity.END : Gravity.START);
        box.addView(UiKit.text(c, label, 12f, R.color.traveller_text_hint, false));
        TextView v = UiKit.text(c, value, 18f, R.color.traveller_text_dark, true);
        v.setPadding(0, UiKit.dp(c, 2), 0, 0);
        box.addView(v);
        return box;
    }

    private View emptyItinerary(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = UiKit.dp(c, 22);
        card.setPadding(pad, UiKit.dp(c, 26), pad, UiKit.dp(c, 26));
        card.addView(UiKit.iconCircle(c, R.drawable.ic_calendar, 52, false));
        TextView title = UiKit.text(c, getString(R.string.ix_trip_empty_title), 15.5f, R.color.traveller_text_dark, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, UiKit.dp(c, 12), 0, 0);
        card.addView(title);
        TextView msg = UiKit.text(c, getString(R.string.tp_itinerary_empty), 13f, R.color.traveller_text_hint, false);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, UiKit.dp(c, 4), 0, 0);
        card.addView(msg);
        return card;
    }

    /** "Day 1" badge, the calendar date of that day when the trip has a start, and the stop count. */
    private View dayHeader(Context c, JsonObject t, int day, int stops, boolean first) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, first ? 0 : 18);
        lp.bottomMargin = UiKit.dp(c, 10);
        row.setLayoutParams(lp);
        TextView badge = UiKit.text(c, getString(R.string.dc_day_number, day), 12.5f, android.R.color.white, true);
        badge.setBackground(UiKit.rounded(c, R.color.traveller_navy, 10));
        badge.setPadding(UiKit.dp(c, 10), UiKit.dp(c, 4), UiKit.dp(c, 10), UiKit.dp(c, 4));
        row.addView(badge);
        String start = Json.date(Json.str(t, "start_date"));
        String date = start.isEmpty() ? "" : DateText.dayAndTime(c, Pickers.plusDays(start, day - 1), null);
        TextView d = UiKit.text(c, date, 13.5f, R.color.traveller_text_dark, true);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.setMarginStart(UiKit.dp(c, 10));
        row.addView(d, dlp);
        row.addView(UiKit.text(c, getResources().getQuantityString(R.plurals.tp_stops, stops, stops),
                12f, R.color.traveller_text_hint, false));
        return row;
    }

    /** The day's stops as a timeline: time and a dot on the left, the stop and its actions on the right. */
    private View dayCard(Context c, List<JsonObject> stops, String currency) {
        LinearLayout card = UiKit.groupCard(c);
        card.setPadding(0, UiKit.dp(c, 6), 0, UiKit.dp(c, 6));
        for (int i = 0; i < stops.size(); i++) {
            card.addView(stopRow(c, stops, i, currency));
        }
        return card;
    }

    private View stopRow(Context c, List<JsonObject> stops, int index, String currency) {
        JsonObject s = stops.get(index);
        boolean first = index == 0;
        boolean last = index == stops.size() - 1;
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setPadding(UiKit.dp(c, 12), 0, UiKit.dp(c, 8), 0);

        // Time column, only when some stop that day has a time.
        if (anyTime(stops)) {
            String time = Json.str(s, "time_slot");
            TextView tv = UiKit.text(c, time.isEmpty() ? "" : DateText.dayAndTime(c, null, time), 12f,
                    R.color.traveller_navy, true);
            tv.setGravity(Gravity.END);
            tv.setPadding(0, UiKit.dp(c, 14), 0, 0);
            row.addView(tv, new LinearLayout.LayoutParams(UiKit.dp(c, 58), ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            row.setPadding(UiKit.dp(c, 4), 0, UiKit.dp(c, 8), 0);
        }

        // Rail: a line through a dot, broken at the ends of the day.
        FrameLayout rail = new FrameLayout(c);
        View line = new View(c);
        line.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
        int dotCenter = UiKit.dp(c, 23);
        // The first stop's line starts at its dot; the last stop's line ends at its dot.
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(UiKit.dp(c, 2),
                last ? dotCenter : ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        llp.topMargin = first ? dotCenter : 0;
        if (!(first && last)) {
            rail.addView(line, llp);
        }
        View dot = new View(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(ContextCompat.getColor(c, R.color.traveller_card_bg));
        d.setStroke(UiKit.dp(c, 3), ContextCompat.getColor(c, R.color.traveller_navy));
        dot.setBackground(d);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(UiKit.dp(c, 14), UiKit.dp(c, 14),
                Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        dlp.topMargin = UiKit.dp(c, 16);
        rail.addView(dot, dlp);
        rail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(UiKit.dp(c, 30), ViewGroup.LayoutParams.MATCH_PARENT);
        row.addView(rail, rlp);

        // Stop.
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, UiKit.dp(c, 12), 0, UiKit.dp(c, 6));
        body.addView(UiKit.text(c, Json.str(s, "activity"), 14.5f, R.color.traveller_text_dark, true));
        JsonObject place = Json.obj(s, "place");
        String placeName = Json.str(place, "name");
        if (!placeName.isEmpty()) {
            body.addView(iconText(c, R.drawable.ic_location_pin, placeName));
        }
        int minutes = Json.integer(s, "duration_minutes");
        double cost = Json.num(s, "estimated_cost");
        if (minutes > 0 || cost > 0) {
            LinearLayout pills = UiKit.pillRow(c);
            if (minutes > 0) {
                UiKit.addPill(pills, durationLabel(minutes), UiKit.Tone.NEUTRAL);
            }
            if (cost > 0) {
                UiKit.addPill(pills, Json.money(cost, currency), UiKit.Tone.INFO);
            }
            ((LinearLayout.LayoutParams) pills.getLayoutParams()).topMargin = UiKit.dp(c, 8);
            body.addView(pills);
        }
        String notes = Json.str(s, "notes");
        if (!notes.isEmpty()) {
            TextView n = UiKit.text(c, notes, 13f, R.color.traveller_text_hint, false);
            n.setPadding(0, UiKit.dp(c, 6), 0, 0);
            body.addView(n);
        }
        body.addView(stopActions(c, stops, index));
        if (!last) {
            View rule = new View(c);
            rule.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1));
            rp.topMargin = UiKit.dp(c, 4);
            body.addView(rule, rp);
        }
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        blp.setMarginStart(UiKit.dp(c, 6));
        row.addView(body, blp);
        return row;
    }

    private static boolean anyTime(List<JsonObject> stops) {
        for (JsonObject s : stops) {
            if (!Json.str(s, "time_slot").isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private String durationLabel(int minutes) {
        if (minutes < 60) {
            return getString(R.string.dc_minutes, minutes);
        }
        int h = minutes / 60;
        int m = minutes % 60;
        return m == 0 ? getString(R.string.ix_trip_hours, h) : getString(R.string.ix_trip_hours_minutes, h, m);
    }

    /** Small icon buttons: move up, move down, remove (with a confirmation). */
    private LinearLayout stopActions(Context c, List<JsonObject> stops, int index) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (index > 0) {
            row.addView(iconButton(c, R.drawable.ic_chevron_right, -90, R.color.traveller_navy,
                    getString(R.string.tp_move_up), v -> move(stops, index, index - 1)));
        }
        if (index < stops.size() - 1) {
            row.addView(iconButton(c, R.drawable.ic_chevron_right, 90, R.color.traveller_navy,
                    getString(R.string.tp_move_down), v -> move(stops, index, index + 1)));
        }
        long stopId = Json.id(stops.get(index));
        row.addView(iconButton(c, R.drawable.ic_chat_trash, 0, R.color.app_danger, getString(R.string.tp_remove),
                v -> Pickers.confirm(c, getString(R.string.tp_remove_title), getString(R.string.tp_remove_message),
                        getString(R.string.tp_remove), true,
                        () -> run(ApiClient.getTravelApi().deleteItinerary(argId(), stopId), null))));
        return row;
    }

    private ImageView iconButton(Context c, int icon, float rotation, int tint, String description,
                                 View.OnClickListener l) {
        ImageView b = new ImageView(c);
        b.setImageResource(icon);
        b.setRotation(rotation);
        b.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, tint)));
        int p = UiKit.dp(c, 9);
        b.setPadding(p, p, p, p);
        b.setContentDescription(description);
        UiKit.makeTappable(b, l);
        b.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(c, 36), UiKit.dp(c, 36)));
        return b;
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
}
