package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.BusinessApi;
import com.example.smarttourismapp.ui.business.BusinessMainActivity;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Small helpers shared by the Business Owner screens: navigation, request building,
 * stat tiles, and form dialogs whose positive button validates before closing.
 */
public final class OwnerUi {

    public static final String ARG_BUSINESS_ID = "business_id";
    public static final String ARG_BUSINESS_NAME = "business_name";
    public static final String ARG_ID = "id";

    private OwnerUi() {
    }

    @NonNull
    public static BusinessApi api() {
        return ApiClient.getBusinessApi();
    }

    /** Pushes a screen onto the business back stack. */
    public static void open(@NonNull Fragment host, @NonNull Fragment target, @NonNull String tag) {
        if (host.getActivity() instanceof BusinessMainActivity) {
            ((BusinessMainActivity) host.getActivity()).openSubScreen(target, tag);
        } else {
            host.getParentFragmentManager().beginTransaction()
                    .replace(((ViewGroup) host.requireView().getParent()).getId(), target, tag)
                    .addToBackStack(tag)
                    .commit();
        }
    }

    @NonNull
    public static <T extends Fragment> T withBusiness(@NonNull T fragment, long businessId, @Nullable String name) {
        android.os.Bundle args = fragment.getArguments() != null ? fragment.getArguments() : new android.os.Bundle();
        args.putLong(ARG_BUSINESS_ID, businessId);
        if (name != null) {
            args.putString(ARG_BUSINESS_NAME, name);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    public static <T extends Fragment> T withId(@NonNull T fragment, long id) {
        android.os.Bundle args = fragment.getArguments() != null ? fragment.getArguments() : new android.os.Bundle();
        args.putLong(ARG_ID, id);
        fragment.setArguments(args);
        return fragment;
    }

    public static long businessId(@NonNull Fragment f) {
        return f.getArguments() != null ? f.getArguments().getLong(ARG_BUSINESS_ID, 0L) : 0L;
    }

    @NonNull
    public static String businessName(@NonNull Fragment f) {
        String n = f.getArguments() != null ? f.getArguments().getString(ARG_BUSINESS_NAME) : null;
        return n == null ? "" : n;
    }

    public static long id(@NonNull Fragment f) {
        return f.getArguments() != null ? f.getArguments().getLong(ARG_ID, 0L) : 0L;
    }

    /** Query map from key/value pairs; empty or null values are skipped. */
    @NonNull
    public static Map<String, String> query(@Nullable String... kv) {
        Map<String, String> map = new HashMap<>();
        if (kv == null) {
            return map;
        }
        for (int i = 0; i + 1 < kv.length; i += 2) {
            if (kv[i + 1] != null && !kv[i + 1].isEmpty()) {
                map.put(kv[i], kv[i + 1]);
            }
        }
        return map;
    }

    @NonNull
    public static String money(double amount) {
        return Json.money(amount, "USD");
    }

    /** Booking/payment/operational status as a readable label. */
    @NonNull
    public static String status(@Nullable String raw) {
        return Json.humanize(raw == null ? "" : raw.toLowerCase(java.util.Locale.US));
    }

    // ------------------------------------------------------------------ stat tiles

    /** Two-column grid of KPI tiles; {@code tiles} holds {label, value} pairs. */
    @NonNull
    public static LinearLayout statGrid(@NonNull Context c, @NonNull List<String[]> tiles) {
        LinearLayout grid = new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout row = null;
        for (int i = 0; i < tiles.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(c);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = UiKit.dp(c, 10);
                grid.addView(row, rlp);
            }
            LinearLayout tile = statTile(c, tiles.get(i)[0], tiles.get(i)[1]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 0) {
                lp.setMarginEnd(UiKit.dp(c, 5));
            } else {
                lp.setMarginStart(UiKit.dp(c, 5));
            }
            row.addView(tile, lp);
        }
        if (tiles.size() % 2 == 1 && row != null) {
            row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        }
        return grid;
    }

    @NonNull
    public static LinearLayout statTile(@NonNull Context c, @NonNull String label, @NonNull String value) {
        LinearLayout tile = new LinearLayout(c);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackgroundResource(R.drawable.bg_profile_card);
        int pad = UiKit.dp(c, 14);
        tile.setPadding(pad, pad, pad, pad);
        TextView v = UiKit.text(c, value, 20f, R.color.traveller_navy, true);
        TextView l = UiKit.text(c, label, 12f, R.color.traveller_text_hint, false);
        tile.addView(v);
        tile.addView(l);
        return tile;
    }

    /** Navigation row inside a group card: icon, title, hint, chevron. */
    @NonNull
    public static View navRow(@NonNull Context c, int icon, @NonNull String title, @Nullable String hint,
                              @NonNull View.OnClickListener onClick) {
        LinearLayout row = UiKit.iconRow(c, icon, title, hint, false);
        row.addView(UiKit.chevron(c));
        UiKit.makeTappable(row, onClick);
        return row;
    }

    /** Adds rows to a group card with dividers between them. */
    @NonNull
    public static LinearLayout group(@NonNull Context c, @NonNull View... rows) {
        LinearLayout card = UiKit.groupCard(c);
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) {
                card.addView(UiKit.groupDivider(c));
            }
            card.addView(rows[i]);
        }
        return card;
    }

    // ------------------------------------------------------------------ forms

    /** Labelled input appended to {@code form}; returns the input. */
    @NonNull
    public static EditText field(@NonNull LinearLayout form, @NonNull String label, @Nullable String hint,
                                 @Nullable String value, int inputType) {
        Context c = form.getContext();
        form.addView(UiKit.label(c, label));
        EditText et = UiKit.input(c, hint, inputType);
        if (value != null) {
            et.setText(value);
        }
        form.addView(et);
        return et;
    }

    @NonNull
    public static TextView selectorField(@NonNull LinearLayout form, @NonNull String label, @Nullable String value) {
        Context c = form.getContext();
        form.addView(UiKit.label(c, label));
        TextView tv = UiKit.selector(c, value);
        form.addView(tv);
        return tv;
    }

    public static final int TEXT = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
    public static final int MULTILINE = TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE;
    public static final int DECIMAL = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
    public static final int SIGNED_DECIMAL = DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED;
    public static final int NUMBER = InputType.TYPE_CLASS_NUMBER;
    public static final int EMAIL = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
    public static final int PHONE = InputType.TYPE_CLASS_PHONE;
    public static final int URI = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI;
    public static final int PASSWORD = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;

    @NonNull
    public static String text(@NonNull EditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    /** Parses a number field; null when empty. Sets an error and returns NaN when malformed. */
    @Nullable
    public static Double number(@NonNull EditText et) {
        String s = text(et);
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            et.setError(et.getContext().getString(R.string.owner_error_number));
            return Double.NaN;
        }
    }

    public static boolean required(@NonNull EditText et) {
        if (text(et).isEmpty()) {
            et.setError(et.getContext().getString(R.string.parity_error_required));
            et.requestFocus();
            return false;
        }
        return true;
    }

    public static void putIfNotEmpty(@NonNull JsonObject body, @NonNull String key, @NonNull EditText et) {
        String v = text(et);
        if (!v.isEmpty()) {
            body.addProperty(key, v);
        }
    }

    /** Validates the form and, when valid, submits; {@code done} closes the dialog. */
    public interface FormSubmit {
        /** Return false to keep the dialog open (invalid input). Call {@code done.run()} on success. */
        boolean submit(@NonNull Runnable done);
    }

    /** Scrollable dialog around a form; the positive button runs {@code onSubmit}. */
    @NonNull
    public static AlertDialog formDialog(@NonNull Context c, @NonNull String title, @NonNull LinearLayout form,
                                         @NonNull String confirmLabel, @NonNull FormSubmit onSubmit) {
        ScrollView scroll = new ScrollView(c);
        int pad = UiKit.dp(c, 20);
        form.setPadding(pad, 0, pad, UiKit.dp(c, 8));
        scroll.addView(form);
        AlertDialog dialog = new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setView(scroll)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(confirmLabel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            View pos = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (onSubmit.submit(dialog::dismiss)) {
                pos.setEnabled(false);
                // re-enabled when the request fails and the dialog stays open
                pos.postDelayed(() -> pos.setEnabled(true), 1500);
            }
        }));
        dialog.show();
        return dialog;
    }

    @NonNull
    public static LinearLayout form(@NonNull Context c) {
        LinearLayout form = new LinearLayout(c);
        form.setOrientation(LinearLayout.VERTICAL);
        return form;
    }

    public interface OnChoice {
        void onChoice(int index);
    }

    /** Simple list of actions or options. */
    public static void choose(@NonNull Context c, @NonNull String title, @NonNull String[] options, @NonNull OnChoice listener) {
        new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setItems(options, (d, which) -> listener.onChoice(which))
                .setNegativeButton(R.string.common_cancel, null)
                .show();
    }

    /** Centered muted text used for empty sections inside detail screens. */
    @NonNull
    public static TextView emptyNote(@NonNull Context c, @NonNull String text) {
        TextView tv = UiKit.caption(c, text);
        tv.setGravity(Gravity.CENTER);
        int pad = UiKit.dp(c, 16);
        tv.setPadding(pad, pad, pad, pad);
        return tv;
    }
}
