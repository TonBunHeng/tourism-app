package com.example.smarttourismapp.ui.business.owner;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * Reviews tab: the owner's businesses with their rating and review count; a tap opens that
 * business's reviews, where the owner replies. (Reviews are fetched per business by the API.)
 */
public class OwnerReviewsTabFragment extends BaseListFragment {

    public OwnerReviewsTabFragment() {
        Bundle args = new Bundle();
        args.putBoolean(ARG_AS_TAB, true);
        setArguments(args);
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_reviews);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return getString(R.string.owner_reviews_tab_hint);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        return OwnerUi.api().businesses(OwnerUi.query("page", String.valueOf(page), "per_page", "15"));
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject b : Json.list(JsonCall.data(body), "businesses")) {
            double rating = Json.num(b, "rating");
            int count = Json.integer(b, "review_count");
            items.add(CardItem.of(Json.id(b), b)
                    .title(Json.str(b, "name"))
                    .subtitle(getResources().getQuantityString(R.plurals.owner_review_count, count, count))
                    .value(UiKit.stars(rating))
                    .image(Json.str(b, "cover_image_url"))
                    .build());
        }
        return items;
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.owner_no_businesses);
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_star;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        OwnerUi.open(this, OwnerUi.withBusiness(new OwnerReviewsFragment(), item.id, item.title), "OWNER_REVIEWS");
    }
}
