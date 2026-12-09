package com.example.smarttourismapp.ui.traveller.account;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.ReviewDialog;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.discover.ReviewViews;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reviews of one place, with write / edit / delete for the traveller's own review. */
public class PlaceReviewsFragment extends BaseDetailFragment {

    private static final String ARG_PLACE_ID = "place_id";
    private static final String ARG_PLACE_NAME = "place_name";

    private boolean working;

    @NonNull
    public static PlaceReviewsFragment newInstance(long placeId, @NonNull String placeName) {
        Bundle args = new Bundle();
        args.putLong(ARG_PLACE_ID, placeId);
        args.putString(ARG_PLACE_NAME, placeName);
        PlaceReviewsFragment f = new PlaceReviewsFragment();
        f.setArguments(args);
        return f;
    }

    private long placeId() {
        return getArguments() != null ? getArguments().getLong(ARG_PLACE_ID) : 0;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.rv_section_title);
    }

    @Override
    protected void load() {
        setHeaderSubtitle(getArguments() != null ? getArguments().getString(ARG_PLACE_NAME) : null);
        showLoading(true);
        Map<String, String> q = new HashMap<>();
        q.put("place_id", String.valueOf(placeId()));
        q.put("per_page", "50");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getReviews(q), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                render(Json.list(JsonCall.data(body), "reviews", "data"));
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    private void render(List<JsonObject> reviews) {
        Context c = requireContext();
        content.removeAllViews();
        User me = SessionManager.getInstance(c).getUser();
        long myId = me != null ? me.getId() : -1;
        JsonObject mine = null;

        LinearLayout summary = UiKit.card(c);
        double sum = 0;
        for (JsonObject r : reviews) {
            sum += Json.num(r, "rating");
            if (myId > 0 && Json.id(r, "user_id") == myId) {
                mine = r;
            }
        }
        double avg = reviews.isEmpty() ? 0 : sum / reviews.size();
        TextView big = UiKit.text(c, reviews.isEmpty() ? "—" : String.format(Locale.US, "%.1f", avg), 34f, R.color.traveller_text_dark, true);
        big.setGravity(Gravity.CENTER);
        summary.addView(big);
        TextView stars = UiKit.text(c, UiKit.stars(avg), 18f, R.color.traveller_star, false);
        stars.setGravity(Gravity.CENTER);
        summary.addView(stars);
        TextView count = UiKit.caption(c, getString(R.string.dc_reviews_count, reviews.size()));
        count.setGravity(Gravity.CENTER);
        summary.addView(count);
        content.addView(summary);

        if (mine != null) {
            LinearLayout own = UiKit.card(c);
            own.addView(UiKit.sectionTitle(c, getString(R.string.rv_yours)));
            ReviewViews.add(own, mine, false);
            own.addView(openLink(c, Json.id(mine)));
            String status = Json.str(mine, "status");
            if (!status.isEmpty() && !"approved".equalsIgnoreCase(status)) {
                own.addView(UiKit.caption(c, getString(R.string.rv_status, Json.humanize(status))));
            }
            JsonObject finalMine = mine;
            com.google.android.material.button.MaterialButton edit = UiKit.button(c, getString(R.string.rv_edit), false);
            edit.setOnClickListener(v -> ReviewDialog.show(c, getString(R.string.rv_edit), Json.integer(finalMine, "rating"),
                    Json.str(finalMine, "title"), Json.str(finalMine, "comment"), (rating, title, comment) ->
                            save(Json.id(finalMine), rating, title, comment)));
            own.addView(edit);
            com.google.android.material.button.MaterialButton delete = UiKit.dangerButton(c, getString(R.string.rv_delete));
            delete.setOnClickListener(v -> Pickers.confirm(c, getString(R.string.rv_delete), getString(R.string.rv_delete_message),
                    getString(R.string.dc_delete), true, () -> remove(Json.id(finalMine))));
            own.addView(delete);
            content.addView(own);
        }

        LinearLayout list = UiKit.card(c);
        list.addView(UiKit.sectionTitle(c, getString(R.string.rv_all)));
        if (reviews.isEmpty()) {
            list.addView(UiKit.body(c, getString(R.string.rv_empty_place)));
        }
        boolean first = true;
        for (JsonObject r : reviews) {
            if (r == mine) {
                continue;
            }
            ReviewViews.add(list, r, !first);
            list.addView(openLink(c, Json.id(r)));
            first = false;
        }
        content.addView(list);

        if (mine == null) {
            setPrimary(getString(R.string.rv_write), v -> {
                if (TravellerNav.isSignedIn(this)) {
                    ReviewDialog.show(c, getString(R.string.rv_write), 0, null, null,
                            (rating, title, comment) -> save(0, rating, title, comment));
                }
            });
        } else {
            setPrimary(null, null);
        }
    }

    private void save(long reviewId, int rating, String title, String comment) {
        if (working) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("place_id", placeId());
        body.addProperty("rating", rating);
        body.addProperty("title", title);
        body.addProperty("comment", comment);
        working = true;
        showLoading(true);
        JsonCall.enqueue(this, reviewId > 0
                ? ApiClient.getTravelApi().updateReview(reviewId, body)
                : ApiClient.getTravelApi().createReview(body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                working = false;
                ActionMessage.showSuccess(PlaceReviewsFragment.this, JsonCall.message(response, getString(R.string.rv_submitted)));
                load();
            }

            @Override
            public void onError(@NonNull String message) {
                working = false;
                showLoading(false);
                ActionMessage.showError(PlaceReviewsFragment.this, message);
            }
        });
    }

    private void remove(long reviewId) {
        if (working) {
            return;
        }
        working = true;
        showLoading(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().deleteReview(reviewId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                working = false;
                ActionMessage.showSuccess(PlaceReviewsFragment.this, getString(R.string.rv_deleted));
                load();
            }

            @Override
            public void onError(@NonNull String message) {
                working = false;
                showLoading(false);
                ActionMessage.showError(PlaceReviewsFragment.this, message);
            }
        });
    }

    /** "Full review ›" link to {@link ReviewDetailFragment} (photos, replies, votes). */
    private android.view.View openLink(Context c, long reviewId) {
        TextView link = UiKit.text(c, getString(R.string.ix_open_review), 12.5f, R.color.app_dialog_accent, true);
        link.setPadding(0, UiKit.dp(c, 6), 0, UiKit.dp(c, 2));
        link.setOnClickListener(v -> com.example.smarttourismapp.ui.traveller.base.TravellerNav.push(
                this, ReviewDetailFragment.newInstance(reviewId)));
        return link;
    }
}
