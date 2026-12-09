package com.example.smarttourismapp.ui.traveller.account;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** Badges the traveller has unlocked or can still earn (web: /achievements). */
public class AchievementsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.ac_title);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return getString(R.string.ac_subtitle);
    }

    @Nullable
    private String activeFilter;

    private boolean signedIn() {
        return getContext() != null
                && com.example.smarttourismapp.data.local.preferences.SessionManager.getInstance(requireContext()).isLoggedIn();
    }

    /** Guests see the catalog only; travellers can narrow to earned or still-locked badges. */
    @Nullable
    @Override
    protected List<String[]> filters() {
        if (!signedIn()) {
            return null;
        }
        return java.util.Arrays.asList(
                new String[]{"", getString(R.string.parity_filter_all)},
                new String[]{"earned", getString(R.string.ix_ach_earned)},
                new String[]{"locked", getString(R.string.ix_ach_locked)});
    }

    /** Signed in: {@code achievements/my} (progress); guest: {@code achievements} (catalog). */
    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        activeFilter = filterKey;
        return signedIn()
                ? ApiClient.getTravelApi().getMyAchievements()
                : ApiClient.getTravelApi().getAchievements();
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> out = new ArrayList<>();
        int points = 0;
        int unlockedCount = 0;
        List<JsonObject> all = Json.list(JsonCall.data(body), "achievements", "data");
        for (JsonObject a : all) {
            boolean unlocked = Json.bool(a, "unlocked", "is_unlocked");
            int pts = Json.integer(a, "points");
            if (unlocked) {
                points += pts;
                unlockedCount++;
            }
            if (("earned".equals(activeFilter) && !unlocked) || ("locked".equals(activeFilter) && unlocked)) {
                continue;
            }
            String when = Json.date(Json.str(a, "unlocked_at"));
            out.add(CardItem.of(Json.id(a), a)
                    .title(Json.str(a, "name", "badge_name", "achievement_name"))
                    .subtitle(Json.str(a, "description"))
                    .meta(unlocked && !when.isEmpty() ? getString(R.string.ac_unlocked_on, when) : "")
                    .value(getString(R.string.ac_points, pts))
                    .badge(getString(unlocked ? R.string.ac_unlocked : R.string.ac_locked),
                            unlocked ? UiKit.Tone.SUCCESS : UiKit.Tone.NEUTRAL)
                    .noImage()
                    .build());
        }
        if (signedIn()) {
            updateHeader(unlockedCount, all.size(), points);
        } else {
            showGuestHint();
        }
        return out;
    }

    private void updateHeader(int unlocked, int total, int points) {
        View root = getView();
        if (root == null) {
            return;
        }
        TextView subtitle = root.findViewById(R.id.tvHeaderSubtitle);
        subtitle.setText(getString(R.string.ac_progress, unlocked, total, points));
        subtitle.setVisibility(View.VISIBLE);
    }

    private void showGuestHint() {
        View root = getView();
        if (root == null) {
            return;
        }
        TextView subtitle = root.findViewById(R.id.tvHeaderSubtitle);
        subtitle.setText(getString(R.string.ix_ach_guest_hint));
        subtitle.setVisibility(View.VISIBLE);
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.ac_empty);
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        boolean unlocked = Json.bool(item.source, "unlocked", "is_unlocked");
        ModernDialog.showInfoDialog(requireContext(), R.drawable.ic_badge_culture,
                getString(unlocked ? R.string.ac_unlocked : R.string.ac_locked),
                item.title, item.subtitle,
                new String[]{getString(R.string.ac_points, Json.integer(item.source, "points"))},
                getString(R.string.common_got_it), null, null, false);
    }
}
