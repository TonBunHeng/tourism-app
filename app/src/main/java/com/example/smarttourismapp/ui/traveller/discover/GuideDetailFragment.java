package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.booking.BookingFormFragment;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.Locale;

import retrofit2.Call;

/** Licensed tour guide profile with call and booking actions. */
public class GuideDetailFragment extends JsonDetailFragment {

    @NonNull
    public static GuideDetailFragment newInstance(long id) {
        GuideDetailFragment f = new GuideDetailFragment();
        f.setArguments(idArgs(id));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.dc_guide_detail_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getGuide(argId());
    }

    @Override
    protected void render(@NonNull JsonObject g) {
        Context c = requireContext();
        setHeaderSubtitle(Json.str(g, "name"));
        content.addView(UiKit.heroImage(c, Json.str(g, "avatar"), 220));

        LinearLayout main = UiKit.card(c);
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, getString(R.string.dc_verified), UiKit.Tone.SUCCESS);
        UiKit.addPill(pills, Json.str(g, "province"), UiKit.Tone.NEUTRAL);
        main.addView(pills);
        main.addView(UiKit.title(c, Json.str(g, "name")));
        double rating = Json.num(g, "rating");
        if (rating > 0) {
            main.addView(UiKit.caption(c, String.format(Locale.US, "★ %.2f", rating) + " • "
                    + getString(R.string.dc_reviews_count, Json.integer(g, "reviews_count"))));
        }
        UiKit.addInfo(main, getString(R.string.dc_languages), String.join(", ", Json.strings(g, "languages")));
        UiKit.addInfo(main, getString(R.string.dc_experience),
                getString(R.string.dc_years_experience, Json.integer(g, "experience_years")));
        UiKit.addInfo(main, getString(R.string.dc_license), Json.str(g, "license_no"));
        UiKit.addInfo(main, getString(R.string.dc_daily_rate), Json.money(Json.num(g, "daily_rate"), "USD") + getString(R.string.bk_per_day));
        content.addView(main);

        String bio = Json.str(g, "bio");
        String specialties = Json.str(g, "specialties");
        if (!bio.isEmpty() || !specialties.isEmpty()) {
            LinearLayout about = UiKit.card(c);
            about.addView(UiKit.sectionTitle(c, getString(R.string.dc_about)));
            if (!bio.isEmpty()) {
                about.addView(UiKit.body(c, bio));
            }
            if (!specialties.isEmpty() && !specialties.equals(bio)) {
                about.addView(UiKit.caption(c, getString(R.string.dc_specialties)));
                about.addView(UiKit.body(c, specialties));
            }
            content.addView(about);
        }

        String phone = Json.str(g, "phone");
        if (!phone.isEmpty()) {
            MaterialButton call = UiKit.button(c, getString(R.string.dc_call, phone), false);
            call.setOnClickListener(v -> openExternal("tel:" + phone.replace(" ", "")));
            content.addView(call);
        }
        setPrimary(getString(R.string.dc_book_guide), v ->
                TravellerNav.pushSignedIn(this, BookingFormFragment.forGuide(g)));
    }
}
