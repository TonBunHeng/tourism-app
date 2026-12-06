package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

/** Renders one review (stars, author, date, title, comment, owner reply) into a card. */
public final class ReviewViews {

    private ReviewViews() {
    }

    public static void add(@NonNull LinearLayout card, @NonNull JsonObject r, boolean withDivider) {
        Context c = card.getContext();
        if (withDivider) {
            card.addView(UiKit.divider(c));
        }
        String author = Json.str(r, "user_name", "author", "user");
        String date = Json.date(Json.str(r, "date", "created_at"));
        card.addView(UiKit.text(c, UiKit.stars(Json.num(r, "rating")), 14f, R.color.traveller_star, false));
        card.addView(UiKit.text(c, DiscoverListFragment.join(author.isEmpty() ? c.getString(R.string.rv_anonymous) : author, date),
                12.5f, R.color.traveller_text_muted, true));
        String title = Json.str(r, "title");
        if (!title.isEmpty()) {
            card.addView(UiKit.text(c, title, 14f, R.color.traveller_text_dark, true));
        }
        String comment = Json.str(r, "comment", "content");
        if (!comment.isEmpty()) {
            card.addView(UiKit.body(c, comment));
        }
        for (JsonObject reply : Json.list(r, "replies")) {
            String text = Json.str(reply, "reply", "comment", "content", "message");
            if (!text.isEmpty()) {
                card.addView(UiKit.caption(c, c.getString(R.string.rv_owner_reply, text)));
            }
        }
    }
}
