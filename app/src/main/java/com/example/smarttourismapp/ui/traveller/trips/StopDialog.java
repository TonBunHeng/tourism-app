package com.example.smarttourismapp.ui.traveller.trips;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/** Form for one itinerary stop; hands back the API payload for /trips/{id}/itineraries. */
final class StopDialog {

    interface OnStop {
        void onStop(@NonNull JsonObject stop);
    }

    private StopDialog() {
    }

    static void show(@NonNull Fragment host, int defaultDay, @NonNull OnStop listener) {
        show(host, defaultDay, 0, null, listener);
    }

    /** {@code placeId}/{@code placeName} preselect a place (e.g. "Add to trip" from a place page). */
    static void show(@NonNull Fragment host, int defaultDay, long placeId, @Nullable String placeName,
                     @NonNull OnStop listener) {
        Context c = host.requireContext();
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(c, 20);
        root.setPadding(pad, 0, pad, UiKit.dp(c, 8));

        root.addView(UiKit.label(c, c.getString(R.string.tp_stop_day)));
        EditText day = UiKit.input(c, "1", InputType.TYPE_CLASS_NUMBER);
        day.setText(String.valueOf(Math.max(1, defaultDay)));
        root.addView(day);

        String[] time = {""};
        root.addView(UiKit.label(c, c.getString(R.string.tp_stop_time)));
        TextView timeField = UiKit.selector(c, c.getString(R.string.tp_stop_time_any));
        timeField.setOnClickListener(v -> Pickers.pickTime(host, c.getString(R.string.tp_stop_time),
                time[0].isEmpty() ? "09:00" : time[0], hm -> {
                    time[0] = hm;
                    timeField.setText(hm);
                }));
        root.addView(timeField);

        root.addView(UiKit.label(c, c.getString(R.string.tp_stop_activity)));
        EditText activity = UiKit.input(c, c.getString(R.string.tp_stop_activity_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (placeName != null) {
            activity.setText(c.getString(R.string.tp_stop_visit, placeName));
        }
        root.addView(activity);

        List<Destination> places = new ArrayList<>(DestinationRepository.getInstance().getDestinations());
        long[] chosenPlace = {placeId};
        root.addView(UiKit.label(c, c.getString(R.string.tp_stop_place)));
        TextView placeField = UiKit.selector(c, placeName != null ? placeName : c.getString(R.string.tp_stop_place_none));
        placeField.setOnClickListener(v -> {
            String[] labels = new String[places.size() + 1];
            labels[0] = c.getString(R.string.tp_stop_place_none);
            int selected = 0;
            for (int i = 0; i < places.size(); i++) {
                Destination d = places.get(i);
                labels[i + 1] = d.getTitle() + (d.getProvince() == null || d.getProvince().isEmpty() ? "" : " • " + d.getProvince());
                if (d.getRemoteId() == chosenPlace[0]) {
                    selected = i + 1;
                }
            }
            ModernDialog.showSingleChoiceSheet(c, c.getString(R.string.tp_stop_place), "", labels, null, selected, index -> {
                if (index == 0) {
                    chosenPlace[0] = 0;
                    placeField.setText(labels[0]);
                } else {
                    Destination d = places.get(index - 1);
                    chosenPlace[0] = d.getRemoteId();
                    placeField.setText(d.getTitle());
                    if (activity.getText().toString().trim().isEmpty()) {
                        activity.setText(c.getString(R.string.tp_stop_visit, d.getTitle()));
                    }
                }
            });
        });
        root.addView(placeField);

        root.addView(UiKit.label(c, c.getString(R.string.tp_stop_cost)));
        EditText cost = UiKit.input(c, "0", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        root.addView(cost);
        root.addView(UiKit.label(c, c.getString(R.string.tp_stop_duration)));
        EditText duration = UiKit.input(c, "60", InputType.TYPE_CLASS_NUMBER);
        root.addView(duration);
        root.addView(UiKit.label(c, c.getString(R.string.tp_field_notes)));
        EditText notes = UiKit.input(c, c.getString(R.string.tp_stop_notes_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        root.addView(notes);

        ScrollView scroll = new ScrollView(c);
        scroll.addView(root);
        AlertDialog dialog = new MaterialAlertDialogBuilder(c)
                .setTitle(R.string.tp_add_stop)
                .setView(scroll)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.tp_add, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String act = activity.getText().toString().trim();
            if (act.isEmpty()) {
                activity.setError(c.getString(R.string.parity_error_required));
                return;
            }
            int dayNumber = parseInt(day.getText().toString(), 1);
            if (dayNumber < 1) {
                day.setError(c.getString(R.string.tp_error_day));
                return;
            }
            JsonObject stop = new JsonObject();
            stop.addProperty("day_number", dayNumber);
            stop.addProperty("activity", act);
            if (!time[0].isEmpty()) {
                stop.addProperty("time_slot", time[0]);
            }
            if (chosenPlace[0] > 0) {
                stop.addProperty("place_id", chosenPlace[0]);
            }
            double costValue = parseDouble(cost.getText().toString());
            if (costValue > 0) {
                stop.addProperty("estimated_cost", costValue);
            }
            int minutes = parseInt(duration.getText().toString(), 0);
            if (minutes > 0) {
                stop.addProperty("duration_minutes", minutes);
            }
            String n = notes.getText().toString().trim();
            if (!n.isEmpty()) {
                stop.addProperty("notes", n);
            }
            dialog.dismiss();
            listener.onStop(stop);
        }));
        dialog.show();
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDouble(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
