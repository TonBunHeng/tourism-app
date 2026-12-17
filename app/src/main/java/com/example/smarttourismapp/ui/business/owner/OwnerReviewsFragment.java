package com.example.smarttourismapp.ui.business.owner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** Reviews of one business ({@code GET .../reviews}, paged) with owner replies ({@code POST .../reply}). */
public class OwnerReviewsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_reviews);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return OwnerUi.businessName(this);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        return OwnerUi.api().reviews(OwnerUi.businessId(this), page, 15);
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject r : Json.list(JsonCall.data(body), "reviews")) {
            int replies = Json.list(r.get("replies")).size();
            String author = Json.str(r, "user_name", "user");
            items.add(CardItem.of(Json.id(r), r)
                    .title(author.isEmpty() ? getString(R.string.owner_guest) : author)
                    .subtitle(Json.str(r, "comment", "title"))
                    .meta(OwnerCards.joinDot(Json.date(Json.str(r, "created_at", "date")),
                            replies > 0 ? getString(R.string.owner_replied) : getString(R.string.owner_awaiting_reply)))
                    .value(UiKit.stars(Json.num(r, "rating")))
                    .badge(OwnerUi.status(Json.str(r, "status")), UiKit.toneFor(Json.str(r, "status")))
                    .noImage()
                    .build());
        }
        return items;
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.owner_no_reviews);
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_star;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        StringBuilder message = new StringBuilder();
        message.append(UiKit.stars(Json.num(item.source, "rating"))).append("\n");
        message.append(Json.str(item.source, "comment", "title"));
        for (JsonObject reply : Json.list(item.source.get("replies"))) {
            message.append("\n\n").append(getString(R.string.owner_reply_by, Json.str(reply, "user")))
                    .append("\n").append(Json.str(reply, "comment", "reply"));
        }
        Pickers.promptText(requireContext(), getString(R.string.owner_reply_to, item.title), message.toString(),
                getString(R.string.owner_reply_hint), null, true, true, getString(R.string.owner_send_reply), text -> {
                    if (text.length() > 2000) {
                        ActionMessage.showError(this, getString(R.string.owner_error_max, 2000));
                        return;
                    }
                    JsonObject body = new JsonObject();
                    body.addProperty("reply", text);
                    JsonCall.enqueue(this, OwnerUi.api().replyReview(OwnerUi.businessId(this), item.id, body), new JsonCall.Result() {
                        @Override
                        public void onSuccess(@NonNull JsonObject res) {
                            ActionMessage.showSuccess(OwnerReviewsFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
                            reload();
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            ActionMessage.showError(OwnerReviewsFragment.this, message);
                        }
                    });
                });
    }
}
