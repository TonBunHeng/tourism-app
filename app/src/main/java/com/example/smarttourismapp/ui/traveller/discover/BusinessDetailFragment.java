package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.ReviewDialog;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.booking.BookingFormFragment;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/**
 * Business page (web: BusinessDetails): contact, services, opening hours, promotions,
 * reviews with "write a review", and booking.
 */
public class BusinessDetailFragment extends JsonDetailFragment {

    private static final int REVIEWS_SHOWN = 5;

    @NonNull
    public static BusinessDetailFragment newInstance(long id) {
        BusinessDetailFragment f = new BusinessDetailFragment();
        f.setArguments(idArgs(id));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.dc_business_detail_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getBusiness(argId());
    }

    @Override
    protected void render(@NonNull JsonObject b) {
        Context c = requireContext();
        String name = Json.str(b, "name");
        String category = Json.str(b, "category");
        setHeaderSubtitle(name);

        String cover = Json.str(b, "cover_image_url");
        if (cover.isEmpty()) {
            List<JsonObject> images = Json.list(b, "images");
            if (!images.isEmpty()) {
                cover = Json.str(images.get(0), "image_url", "url", "path");
            }
        }
        content.addView(UiKit.heroImage(c, cover, 200));

        LinearLayout main = UiKit.card(c);
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, category, UiKit.Tone.INFO);
        UiKit.addPill(pills, Json.str(b, "price_range"), UiKit.Tone.NEUTRAL);
        main.addView(pills);
        main.addView(UiKit.title(c, name));
        double rating = Json.num(b, "rating");
        if (rating > 0) {
            main.addView(UiKit.caption(c, String.format(Locale.US, "★ %.1f", rating) + " • "
                    + getString(R.string.dc_reviews_count, Json.integer(b, "review_count"))));
        }
        UiKit.addInfo(main, getString(R.string.dc_province), Json.str(b, "province"));
        UiKit.addInfo(main, getString(R.string.common_label_address), Json.str(b, "address"));
        UiKit.addInfo(main, getString(R.string.common_label_phone), Json.str(b, "phone"));
        // The owner's Website Builder site, sent only while it is published and live.
        // Shown by the link name the owner set in the builder, else the business name.
        String siteUrl = Json.str(b, "site_url");
        if (!siteUrl.isEmpty()) {
            String siteName = Json.str(b, "site_name");
            UiKit.addLinkInfo(main, getString(R.string.dc_website), siteName.isEmpty() ? name : siteName,
                    v -> openExternal(siteUrl));
        }
        UiKit.addInfo(main, getString(R.string.common_label_email), Json.str(b, "email"));
        UiKit.addInfo(main, getString(R.string.dc_website), Json.str(b, "website"));
        String description = Json.str(b, "description");
        if (!description.isEmpty()) {
            main.addView(UiKit.divider(c));
            main.addView(UiKit.body(c, description));
        }
        content.addView(main);

        addContactButtons(c, b, name);
        addServices(c, b);
        addHours(c, b);
        addPromotions(c, b);
        addLazySection(c, true);
        addLazySection(c, false);

        LinearLayout reviews = UiKit.card(c);
        reviews.addView(UiKit.sectionTitle(c, getString(R.string.rv_section_title)));
        reviews.addView(UiKit.caption(c, getString(R.string.rv_loading)));
        content.addView(reviews);
        loadReviews(reviews);

        setPrimary(getString(R.string.dc_book_business), v ->
                TravellerNav.pushSignedIn(this, BookingFormFragment.forBusiness(argId(), name, category, Json.str(b, "cover_image_url"))));
    }

    private void addContactButtons(Context c, JsonObject b, String name) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String phone = Json.str(b, "phone");
        if (!phone.isEmpty()) {
            MaterialButton call = UiKit.button(c, getString(R.string.dc_call_short), false);
            call.setOnClickListener(v -> openExternal("tel:" + phone.replace(" ", "")));
            row.addView(call, weighted(c, true));
        }
        MaterialButton map = UiKit.button(c, getString(R.string.dc_open_map), false);
        String label = Json.str(b, "address").isEmpty() ? name : name + ", " + Json.str(b, "address");
        map.setOnClickListener(v -> openExternal(mapUri(Json.num(b, "latitude"), Json.num(b, "longitude"), label)));
        row.addView(map, weighted(c, false));
        String website = Json.str(b, "website");
        if (!website.isEmpty()) {
            MaterialButton web = UiKit.button(c, getString(R.string.dc_website), false);
            web.setOnClickListener(v -> openExternal(website.startsWith("http") ? website : "https://" + website));
            row.addView(web, weighted(c, true));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiKit.dp(c, 12);
        row.setLayoutParams(lp);
        content.addView(row);
    }

    private LinearLayout.LayoutParams weighted(Context c, boolean gapStart) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (gapStart) {
            lp.setMarginStart(UiKit.dp(c, 4));
            lp.setMarginEnd(UiKit.dp(c, 4));
        }
        return lp;
    }

    private void addServices(Context c, JsonObject b) {
        List<JsonObject> services = Json.list(b, "services");
        if (services.isEmpty()) {
            return;
        }
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(R.string.dc_services)));
        for (JsonObject s : services) {
            double price = Json.num(s, "price");
            card.addView(UiKit.infoRow(c, Json.str(s, "name"),
                    price > 0 ? Json.money(price, Json.str(s, "currency")) : getString(R.string.bk_free)));
            String desc = Json.str(s, "description");
            int minutes = Json.integer(s, "duration_minutes");
            String meta = DiscoverListFragment.join(desc, minutes > 0 ? getString(R.string.dc_minutes, minutes) : "");
            if (!meta.isEmpty()) {
                card.addView(UiKit.caption(c, meta));
            }
        }
        content.addView(card);
    }

    private void addHours(Context c, JsonObject b) {
        List<JsonObject> hours = Json.list(b, "hours");
        if (hours.isEmpty()) {
            return;
        }
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(R.string.dc_opening_hours)));
        for (JsonObject h : hours) {
            String day = Json.humanize(Json.str(h, "day", "day_of_week"));
            String value = Json.bool(h, "is_closed")
                    ? getString(R.string.dc_closed)
                    : shortTime(Json.str(h, "open_time")) + " – " + shortTime(Json.str(h, "close_time"));
            card.addView(UiKit.infoRow(c, day, value));
        }
        content.addView(card);
    }

    private void addPromotions(Context c, JsonObject b) {
        List<JsonObject> promos = Json.list(b, "promotions");
        if (promos.isEmpty()) {
            return;
        }
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(R.string.dc_promotions)));
        for (JsonObject p : promos) {
            // Promotion banner picture, as on the web business page.
            String banner = Json.str(p, "banner_url");
            if (!banner.isEmpty()) {
                ImageView bannerView = UiKit.heroImage(c, banner, 140);
                ((LinearLayout.LayoutParams) bannerView.getLayoutParams()).topMargin = UiKit.dp(c, 6);
                ((LinearLayout.LayoutParams) bannerView.getLayoutParams()).bottomMargin = UiKit.dp(c, 8);
                bannerView.setContentDescription(Json.str(p, "title"));
                card.addView(bannerView);
            }
            double pct = Json.num(p, "discount_percentage");
            double amount = Json.num(p, "discount_amount");
            String discount = pct > 0 ? String.format(Locale.US, "-%.0f%%", pct) : amount > 0 ? "-" + Json.money(amount, "USD") : "";
            card.addView(UiKit.infoRow(c, Json.str(p, "title"), discount));
            String code = Json.str(p, "promo_code");
            String meta = DiscoverListFragment.join(Json.str(p, "description"),
                    code.isEmpty() ? "" : getString(R.string.dc_promo_code, code),
                    Json.str(p, "end_date").isEmpty() ? "" : getString(R.string.dc_until, Json.date(Json.str(p, "end_date"))));
            if (!meta.isEmpty()) {
                card.addView(UiKit.caption(c, meta));
            }
        }
        content.addView(card);
    }

    /**
     * Photo gallery ({@code businesses/{id}/gallery}) or events ({@code businesses/{id}/events}),
     * loaded after the page; the card stays hidden when there is nothing to show.
     */
    private void addLazySection(Context c, boolean gallery) {
        LinearLayout card = UiKit.card(c);
        card.setVisibility(android.view.View.GONE);
        content.addView(card);
        Call<JsonObject> call = gallery
                ? ApiClient.getTravelApi().getBusinessGallery(argId())
                : ApiClient.getTravelApi().getBusinessEvents(argId());
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                List<JsonObject> items = Json.list(JsonCall.data(body), "data", "items");
                if (items.isEmpty()) {
                    return;
                }
                card.setVisibility(android.view.View.VISIBLE);
                if (gallery) {
                    renderGallery(card, items);
                } else {
                    renderEvents(card, items);
                }
            }

            @Override
            public void onError(@NonNull String message) {
                // Optional section: the rest of the page is already useful.
            }
        });
    }

    private void renderGallery(LinearLayout card, List<JsonObject> images) {
        Context c = requireContext();
        card.addView(UiKit.sectionTitle(c, getString(R.string.ix_business_gallery, images.size())));
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(c);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(strip);
        int size = UiKit.dp(c, 120);
        for (JsonObject img : images) {
            String url = Json.str(img, "image_url");
            android.widget.ImageView iv = new android.widget.ImageView(c);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginEnd(UiKit.dp(c, 8));
            iv.setLayoutParams(lp);
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            String caption = Json.str(img, "caption");
            iv.setContentDescription(caption.isEmpty() ? getString(R.string.ix_photo) : caption);
            UiKit.loadImage(iv, url);
            iv.setOnClickListener(v -> openExternal(ApiClient.resolveMediaUrl(url)));
            strip.addView(iv);
        }
        card.addView(scroll);
    }

    private void renderEvents(LinearLayout card, List<JsonObject> events) {
        Context c = requireContext();
        card.addView(UiKit.sectionTitle(c, getString(R.string.ix_business_events)));
        for (int i = 0; i < events.size(); i++) {
            JsonObject e = events.get(i);
            if (i > 0) {
                card.addView(UiKit.divider(c));
            }
            android.widget.TextView title = UiKit.text(c, Json.str(e, "title"), 14f, R.color.traveller_text_dark, true);
            card.addView(title);
            card.addView(UiKit.caption(c, DiscoverListFragment.join(DiscoverListFragment.eventDates(e),
                    Json.str(e, "location"), Json.humanize(Json.str(e, "status")))));
            long eventId = Json.id(e);
            title.setOnClickListener(v -> TravellerNav.push(this, EventDetailFragment.newInstance(eventId)));
        }
    }

    private static String shortTime(String t) {
        return t.length() >= 5 ? t.substring(0, 5) : t;
    }

    private void loadReviews(LinearLayout card) {
        JsonCall.enqueue(this, ApiClient.getTravelApi().getBusinessReviews(argId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                renderReviews(card, Json.list(JsonCall.data(body), "reviews", "data"));
            }

            @Override
            public void onError(@NonNull String message) {
                renderReviews(card, java.util.Collections.emptyList());
            }
        });
    }

    private void renderReviews(LinearLayout card, List<JsonObject> reviews) {
        Context c = requireContext();
        card.removeAllViews();
        card.addView(UiKit.sectionTitle(c, getString(R.string.rv_section_title)));
        if (reviews.isEmpty()) {
            card.addView(UiKit.body(c, getString(R.string.rv_empty)));
        }
        for (int i = 0; i < Math.min(REVIEWS_SHOWN, reviews.size()); i++) {
            ReviewViews.add(card, reviews.get(i), i > 0);
        }
        MaterialButton write = UiKit.button(c, getString(R.string.rv_write), false);
        write.setOnClickListener(v -> {
            if (!TravellerNav.isSignedIn(this)) {
                return;
            }
            ReviewDialog.show(c, getString(R.string.rv_write), 0, null, null, (rating, title, comment) -> {
                JsonObject body = new JsonObject();
                body.addProperty("rating", rating);
                if (!title.isEmpty()) {
                    body.addProperty("title", title);
                }
                body.addProperty("comment", comment);
                JsonCall.enqueue(this, ApiClient.getTravelApi().createBusinessReview(argId(), body), new JsonCall.Result() {
                    @Override
                    public void onSuccess(@NonNull JsonObject response) {
                        ActionMessage.showSuccess(BusinessDetailFragment.this,
                                JsonCall.message(response, getString(R.string.rv_submitted)));
                        loadReviews(card);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        ActionMessage.showError(BusinessDetailFragment.this, message);
                    }
                });
            });
        });
        card.addView(write);
    }
}
