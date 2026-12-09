package com.example.smarttourismapp.ui.traveller.account;

import android.content.Context;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.discover.ReviewViews;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.List;

import retrofit2.Call;

/**
 * One review ({@code GET travel/reviews/{id}}): photos, verified flag, helpful votes and owner
 * replies. The server only returns unapproved reviews to their author.
 */
public class ReviewDetailFragment extends JsonDetailFragment {

    @NonNull
    public static ReviewDetailFragment newInstance(long reviewId) {
        ReviewDetailFragment f = new ReviewDetailFragment();
        f.setArguments(idArgs(reviewId));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.ix_review_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getReview(argId());
    }

    @Override
    protected void render(@NonNull JsonObject r) {
        Context c = requireContext();
        setHeaderSubtitle(Json.str(r, "place_name"));
        LinearLayout card = UiKit.card(c);
        LinearLayout pills = UiKit.pillRow(c);
        if (Json.bool(r, "is_verified")) {
            UiKit.addPill(pills, getString(R.string.ix_verified_visit), UiKit.Tone.SUCCESS);
        }
        String status = Json.str(r, "status");
        if (!status.isEmpty() && !"approved".equalsIgnoreCase(status)) {
            UiKit.addPill(pills, Json.humanize(status), UiKit.toneFor(status));
        }
        if (pills.getChildCount() > 0) {
            card.addView(pills);
        }
        ReviewViews.add(card, r, false);
        card.addView(UiKit.caption(c, getString(R.string.ix_review_votes,
                Json.integer(r, "likes_count"), Json.integer(r, "dislikes_count"))));
        content.addView(card);

        List<String> images = Json.strings(r, "images");
        if (!images.isEmpty()) {
            LinearLayout photos = UiKit.card(c);
            photos.addView(UiKit.sectionTitle(c, getString(R.string.ix_business_gallery, images.size())));
            HorizontalScrollView scroll = new HorizontalScrollView(c);
            scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout strip = new LinearLayout(c);
            strip.setOrientation(LinearLayout.HORIZONTAL);
            scroll.addView(strip);
            int size = UiKit.dp(c, 120);
            for (String url : images) {
                ImageView iv = new ImageView(c);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                lp.setMarginEnd(UiKit.dp(c, 8));
                iv.setLayoutParams(lp);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setContentDescription(getString(R.string.ix_photo));
                UiKit.loadImage(iv, url);
                iv.setOnClickListener(v -> openExternal(ApiClient.resolveMediaUrl(url)));
                strip.addView(iv);
            }
            photos.addView(scroll);
            content.addView(photos);
        }
    }
}
