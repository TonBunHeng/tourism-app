package com.example.smarttourismapp.ui.traveller.account;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/**
 * Badges the traveller has unlocked or can still earn (web: /achievements). Signed in, a progress
 * card sits over the earned badges and the ones still to unlock; guests see the catalog with a
 * prompt to sign in.
 */
public class AchievementsFragment extends BaseDetailFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.ac_title);
    }

    private boolean signedIn() {
        return getContext() != null && SessionManager.getInstance(requireContext()).isLoggedIn();
    }

    /** Signed in: {@code achievements/my} (progress); guest: {@code achievements} (catalog). */
    @Override
    protected void load() {
        setHeaderSubtitle(getString(R.string.ac_subtitle));
        boolean member = signedIn();
        Call<JsonObject> call = member
                ? ApiClient.getTravelApi().getMyAchievements()
                : ApiClient.getTravelApi().getAchievements();
        showLoading(true);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                render(Json.list(JsonCall.data(body), "achievements", "data"), member);
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                renderError(message);
            }
        });
    }

    private void render(@NonNull List<JsonObject> all, boolean member) {
        content.removeAllViews();
        if (all.isEmpty()) {
            showMessage(getString(R.string.ac_empty));
            return;
        }
        Context c = requireContext();
        List<JsonObject> earned = new ArrayList<>();
        List<JsonObject> locked = new ArrayList<>();
        int points = 0;
        for (JsonObject a : all) {
            if (member && unlocked(a)) {
                earned.add(a);
                points += Json.integer(a, "points");
            } else {
                locked.add(a);
            }
        }

        content.addView(member ? summaryCard(c, earned.size(), all.size(), points) : guestCard(c));
        if (!earned.isEmpty()) {
            content.addView(UiKit.groupLabel(c, sectionLabel(R.string.ix_ach_earned, earned.size()), true));
            addGrid(c, earned);
        }
        if (!locked.isEmpty()) {
            int label = member ? R.string.ix_ach_to_unlock : R.string.ix_ach_all_badges;
            content.addView(UiKit.groupLabel(c, sectionLabel(label, locked.size()), true));
            addGrid(c, locked);
        }
    }

    private String sectionLabel(int res, int count) {
        return getString(res) + " · " + String.format(Locale.getDefault(), "%d", count);
    }

    private static boolean unlocked(@NonNull JsonObject a) {
        return Json.bool(a, "unlocked", "is_unlocked");
    }

    // ------------------------------------------------------------------ top card

    /** Navy card: trophy, "3 of 6 badges earned", points, and a gold progress bar. */
    @NonNull
    private View summaryCard(@NonNull Context c, int earned, int total, int points) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UiKit.rounded(c, R.color.traveller_navy, 20));
        int pad = UiKit.dp(c, 18);
        card.setPadding(pad, pad, pad, pad);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout trophy = new FrameLayout(c);
        GradientDrawable halo = new GradientDrawable();
        halo.setShape(GradientDrawable.OVAL);
        halo.setColor(0x26FFFFFF);
        trophy.setBackground(halo);
        ImageView icon = new ImageView(c);
        icon.setImageResource(R.drawable.ic_trophy);
        icon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.notif_accent_gold)));
        int iconSize = UiKit.dp(c, 26);
        trophy.addView(icon, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
        top.addView(trophy, new LinearLayout.LayoutParams(UiKit.dp(c, 52), UiKit.dp(c, 52)));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView headline = UiKit.text(c, getString(R.string.ix_ach_summary, earned, total), 18f, android.R.color.white, true);
        texts.addView(headline);
        int left = total - earned;
        String sub = left > 0 ? getString(R.string.ix_ach_left, left) : getString(R.string.ix_ach_all_done);
        TextView subtitle = UiKit.text(c, sub, 13f, android.R.color.white, false);
        subtitle.setAlpha(0.8f);
        subtitle.setPadding(0, UiKit.dp(c, 2), 0, 0);
        texts.addView(subtitle);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(UiKit.dp(c, 14));
        tlp.setMarginEnd(UiKit.dp(c, 8));
        top.addView(texts, tlp);

        top.addView(pointsBadge(c, points));
        card.addView(top);

        card.addView(progressBar(c, earned, total));
        card.setContentDescription(getString(R.string.ac_progress, earned, total, points));
        return card;
    }

    /** Gold star with the points total, on the right of the summary card. */
    @NonNull
    private View pointsBadge(@NonNull Context c, int points) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView value = UiKit.text(c, String.format(Locale.getDefault(), "%d", points), 20f, R.color.notif_accent_gold, true);
        value.setGravity(Gravity.CENTER);
        box.addView(value);
        TextView unit = UiKit.text(c, getString(R.string.ix_ach_points_label), 11f, android.R.color.white, true);
        unit.setAlpha(0.75f);
        unit.setAllCaps(true);
        unit.setGravity(Gravity.CENTER);
        box.addView(unit);
        return box;
    }

    /** Rounded track with a gold fill the width of the earned share. */
    @NonNull
    private View progressBar(@NonNull Context c, int earned, int total) {
        LinearLayout track = new LinearLayout(c);
        track.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setColor(0x33FFFFFF);
        trackBg.setCornerRadius(UiKit.dp(c, 4));
        track.setBackground(trackBg);
        track.setWeightSum(Math.max(total, 1));
        if (earned > 0) {
            View fill = new View(c);
            fill.setBackground(UiKit.rounded(c, R.color.notif_accent_gold, 4));
            track.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, earned));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 8));
        lp.topMargin = UiKit.dp(c, 16);
        track.setLayoutParams(lp);
        track.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return track;
    }

    /** Guests: why to sign in, with the button that does it. */
    @NonNull
    private View guestCard(@NonNull Context c) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 18);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(UiKit.iconCircle(c, R.drawable.ic_trophy, 48, false));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(UiKit.text(c, getString(R.string.ix_ach_guest_title), 15.5f, R.color.traveller_text_dark, true));
        TextView hint = UiKit.text(c, getString(R.string.ix_ach_guest_hint), 12.5f, R.color.traveller_text_hint, false);
        hint.setPadding(0, UiKit.dp(c, 2), 0, 0);
        texts.addView(hint);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(UiKit.dp(c, 14));
        row.addView(texts, tlp);
        card.addView(row);

        MaterialButton signIn = UiKit.button(c, getString(R.string.ix_ach_sign_in), true);
        signIn.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), SignInActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
        ((LinearLayout.LayoutParams) signIn.getLayoutParams()).topMargin = UiKit.dp(c, 16);
        card.addView(signIn);
        return card;
    }

    // ------------------------------------------------------------------ badge grid

    /** Two tiles per row; tiles in a row share the taller one's height. */
    private void addGrid(@NonNull Context c, @NonNull List<JsonObject> items) {
        int gap = UiKit.dp(c, 12);
        for (int i = 0; i < items.size(); i += 2) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                rlp.topMargin = gap;
            }
            row.setLayoutParams(rlp);
            for (int j = 0; j < 2; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                if (j == 1) {
                    lp.setMarginStart(gap);
                }
                if (i + j < items.size()) {
                    row.addView(tile(c, items.get(i + j)), lp);
                } else {
                    row.addView(new View(c), lp);
                }
            }
            content.addView(row);
        }
    }

    @NonNull
    private View tile(@NonNull Context c, @NonNull JsonObject a) {
        boolean member = signedIn();
        boolean done = member && unlocked(a);
        String name = Json.str(a, "name", "badge_name", "achievement_name");
        String description = Json.str(a, "description");
        int pts = Json.integer(a, "points");

        LinearLayout tile = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 14);
        tile.setPadding(pad, pad, pad, pad);

        // Icon, with a small lock at the far end while the badge is still locked.
        FrameLayout head = new FrameLayout(c);
        head.addView(badgeIcon(c, a, done), new FrameLayout.LayoutParams(UiKit.dp(c, 48), UiKit.dp(c, 48)));
        if (member && !done) {
            ImageView lock = new ImageView(c);
            lock.setImageResource(R.drawable.ic_biz_lock);
            lock.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_hint)));
            head.addView(lock, new FrameLayout.LayoutParams(UiKit.dp(c, 16), UiKit.dp(c, 16), Gravity.END | Gravity.TOP));
        }
        tile.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = UiKit.text(c, name, 14.5f, R.color.traveller_text_dark, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, UiKit.dp(c, 12), 0, 0);
        tile.addView(title);

        if (!description.isEmpty()) {
            TextView desc = UiKit.text(c, description, 12f, R.color.traveller_text_hint, false);
            desc.setMaxLines(3);
            desc.setEllipsize(TextUtils.TruncateAt.END);
            desc.setLineSpacing(0, 1.1f);
            desc.setPadding(0, UiKit.dp(c, 4), 0, 0);
            tile.addView(desc);
        }

        // Pushes the footer to the bottom so a row's tiles line up.
        tile.addView(new View(c), new LinearLayout.LayoutParams(0, 0, 1f));

        TextView pill = UiKit.pill(c, getString(R.string.ac_points, pts), UiKit.Tone.NEUTRAL);
        if (done) {
            GradientDrawable gold = new GradientDrawable();
            gold.setCornerRadius(UiKit.dp(c, 12));
            gold.setColor(ContextCompat.getColor(c, R.color.msg_warning_bg));
            pill.setBackground(gold);
            pill.setTextColor(ContextCompat.getColor(c, R.color.msg_warning_accent));
        }
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = UiKit.dp(c, 12);
        tile.addView(pill, plp);

        String when = done ? DateText.day(c, Json.str(a, "unlocked_at")) : "";
        if (!when.isEmpty()) {
            TextView date = UiKit.text(c, getString(R.string.ac_unlocked_on, when), 11.5f, R.color.traveller_tag_green_text, true);
            date.setPadding(0, UiKit.dp(c, 6), 0, 0);
            tile.addView(date);
        }

        String state = getString(done ? R.string.ac_unlocked : R.string.ac_locked);
        tile.setContentDescription(member ? name + ", " + state + ", " + getString(R.string.ac_points, pts) : name);
        tile.setForeground(rippleForeground(c));
        tile.setOnClickListener(v -> showDetails(a, done, when));
        return tile;
    }

    /** Gold circle once earned; grey while locked or for guests browsing the catalog. */
    @NonNull
    private View badgeIcon(@NonNull Context c, @NonNull JsonObject a, boolean done) {
        FrameLayout circle = new FrameLayout(c);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(ContextCompat.getColor(c, done ? R.color.msg_warning_bg : R.color.app_surface_subtle));
        if (!done) {
            bg.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.app_divider));
        }
        circle.setBackground(bg);
        ImageView iv = new ImageView(c);
        iv.setImageResource(iconFor(Json.str(a, "icon")));
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c,
                done ? R.color.msg_warning_accent : R.color.traveller_text_hint)));
        int size = UiKit.dp(c, 24);
        circle.addView(iv, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        circle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return circle;
    }

    @Nullable
    private static android.graphics.drawable.Drawable rippleForeground(@NonNull Context c) {
        android.util.TypedValue ripple = new android.util.TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        return ContextCompat.getDrawable(c, ripple.resourceId);
    }

    /** The backend names a Lucide icon per badge; map those to the app's own drawables. */
    @VisibleForTesting
    @DrawableRes
    static int iconFor(@Nullable String icon) {
        String key = icon == null ? "" : icon.trim().toLowerCase(Locale.US).replace("-", "").replace("_", "");
        switch (key) {
            case "landmark":
                return R.drawable.ic_badge_culture;
            case "trees":
            case "tree":
            case "leaf":
                return R.drawable.ic_tree;
            case "sparkles":
            case "sparkle":
                return R.drawable.ic_ai_sparkle;
            case "compass":
                return R.drawable.ic_compass;
            case "mappin":
            case "map":
                return R.drawable.ic_location_pin;
            case "sunrise":
            case "sun":
                return R.drawable.ic_badge_sunrise;
            case "star":
                return R.drawable.ic_star;
            default:
                return R.drawable.ic_trophy;
        }
    }

    private void showDetails(@NonNull JsonObject a, boolean done, @NonNull String when) {
        boolean member = signedIn();
        List<String> facts = new ArrayList<>();
        facts.add(getString(R.string.ac_points, Json.integer(a, "points")));
        if (!when.isEmpty()) {
            facts.add(getString(R.string.ac_unlocked_on, when));
        }
        String kicker = member ? getString(done ? R.string.ac_unlocked : R.string.ac_locked) : getString(R.string.ac_title);
        ModernDialog.showInfoDialog(requireContext(), iconFor(Json.str(a, "icon")),
                kicker,
                Json.str(a, "name", "badge_name", "achievement_name"),
                Json.str(a, "description"),
                facts.toArray(new String[0]),
                getString(R.string.common_got_it), null, null, false);
    }

    // ------------------------------------------------------------------ errors

    private void renderError(@NonNull String message) {
        content.removeAllViews();
        Context c = requireContext();
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, UiKit.dp(c, 60), 0, 0);
        TextView tv = UiKit.body(c, message);
        tv.setGravity(Gravity.CENTER);
        box.addView(tv);
        MaterialButton retry = UiKit.button(c, getString(R.string.ix_tools_try_again), false);
        retry.setOnClickListener(v -> load());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 14);
        box.addView(retry, lp);
        content.addView(box);
    }
}
