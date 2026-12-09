package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.ui.traveller.TravellerDestinationDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.Locale;

/** Opens a place embedded in another payload (province, category, map) on the destination page. */
public final class PlaceLinks {

    private static final Gson GSON = new Gson();

    private PlaceLinks() {
    }

    /** Parses a {@code TravelPlaceResource} object; null when it has no id. */
    @Nullable
    public static PlaceDto toDto(@NonNull JsonObject place) {
        try {
            PlaceDto dto = GSON.fromJson(place, PlaceDto.class);
            return dto != null && dto.getId() > 0 ? dto : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static void open(@NonNull Fragment from, @NonNull JsonObject place) {
        PlaceDto dto = toDto(place);
        if (dto == null) {
            return;
        }
        Destination destination = DestinationRepository.getInstance().destinationForPlace(dto);
        TravellerNav.push(from, TravellerDestinationDetailFragment.newInstance(destination));
    }

    /** Thumbnail + name + "category • province • ★ rating" row that opens the place. */
    @NonNull
    public static View row(@NonNull Fragment host, @NonNull JsonObject place) {
        Context c = host.requireContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.bg_card_action_button);
        int pad = UiKit.dp(c, 8);
        row.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 8);
        row.setLayoutParams(lp);

        ImageView thumb = new ImageView(c);
        int size = UiKit.dp(c, 56);
        thumb.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setContentDescription(null);
        UiKit.loadImage(thumb, Json.str(place, "image_url", "image"));
        row.addView(thumb);

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(UiKit.dp(c, 12));
        texts.setLayoutParams(tlp);
        texts.addView(UiKit.text(c, Json.str(place, "name"), 14f, R.color.traveller_text_dark, true));
        double rating = Json.num(place, "rating");
        texts.addView(UiKit.caption(c, DiscoverListFragment.join(
                Json.str(place, "category_name", "category"),
                Json.str(place, "province_name", "province"),
                rating > 0 ? String.format(Locale.US, "★ %.1f", rating) : "")));
        row.addView(texts);

        row.setContentDescription(Json.str(place, "name"));
        row.setOnClickListener(v -> open(host, place));
        return row;
    }
}
