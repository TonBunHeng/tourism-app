package com.example.smarttourismapp.ui.traveller.discover;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;
import com.example.smarttourismapp.ui.traveller.TravellerSavedFragment;
import com.example.smarttourismapp.ui.traveller.account.AchievementsFragment;
import com.example.smarttourismapp.ui.traveller.account.HelpCenterFragment;
import com.example.smarttourismapp.ui.traveller.ai.AiToolsFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.booking.BookingsFragment;
import com.example.smarttourismapp.ui.traveller.booking.PaymentsFragment;
import com.example.smarttourismapp.ui.traveller.booking.TicketsFragment;
import com.example.smarttourismapp.ui.traveller.tools.TravelToolsFragment;
import com.example.smarttourismapp.ui.traveller.trips.TripsFragment;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

/**
 * Every traveller feature in one place (the home "More" tile): an AI planner banner, then
 * Discover, Plan your trip, Book &amp; pay and You, each a grid of same-size tiles.
 */
public class PlanAndBookFragment extends Fragment {

    private static final int COLUMNS = 2;

    public static PlanAndBookFragment newInstance() {
        return new PlanAndBookFragment();
    }

    /** One tile: icon, title, one-line description and what a tap opens. */
    private static final class Tile {
        final int icon;
        final int title;
        final int subtitle;
        final Runnable open;

        Tile(@DrawableRes int icon, @StringRes int title, @StringRes int subtitle, @NonNull Runnable open) {
            this.icon = icon;
            this.title = title;
            this.subtitle = subtitle;
            this.open = open;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_plan_and_book, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((TextView) view.findViewById(R.id.tvHeaderTitle)).setText(R.string.home_discover_title);
        TextView subtitle = view.findViewById(R.id.tvHeaderSubtitle);
        subtitle.setText(R.string.home_plan_book_subtitle);
        subtitle.setVisibility(View.VISIBLE);
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        Context c = requireContext();
        LinearLayout content = view.findViewById(R.id.planContent);
        content.addView(aiPlannerCard(c));

        section(c, content, R.string.pb_section_discover, false, list(
                new Tile(R.drawable.ic_compass, R.string.home_tile_tours, R.string.home_tile_tours_desc,
                        () -> discover(DiscoverListFragment.KIND_TOURS)),
                new Tile(R.drawable.ic_crowd, R.string.home_tile_guides, R.string.home_tile_guides_desc,
                        () -> discover(DiscoverListFragment.KIND_GUIDES)),
                new Tile(R.drawable.ic_calendar, R.string.dc_events_title, R.string.home_tile_events_desc,
                        () -> discover(DiscoverListFragment.KIND_EVENTS)),
                new Tile(R.drawable.ic_biz_store, R.string.home_tile_businesses, R.string.home_tile_businesses_desc,
                        () -> discover(DiscoverListFragment.KIND_BUSINESSES)),
                new Tile(R.drawable.ic_location_pin, R.string.ix_provinces_title, R.string.pb_provinces_sub,
                        () -> discover(DiscoverListFragment.KIND_PROVINCES)),
                new Tile(R.drawable.ic_grid_view, R.string.ix_categories_title, R.string.pb_categories_sub,
                        () -> discover(DiscoverListFragment.KIND_CATEGORIES)),
                new Tile(R.drawable.ic_hl_camera, R.string.home_tile_gallery, R.string.home_tile_gallery_desc,
                        () -> discover(DiscoverListFragment.KIND_GALLERIES)),
                new Tile(R.drawable.ic_nav_map, R.string.ix_map_title, R.string.pb_map_sub, () -> {
                    if (getActivity() instanceof TravellerMainActivity) {
                        ((TravellerMainActivity) getActivity()).openMapTab();
                    }
                })));

        section(c, content, R.string.pb_section_plan, true, list(
                new Tile(R.drawable.ic_chat_message_square, R.string.pb_ai_chat_title, R.string.pb_ai_chat_sub, () -> {
                    if (getActivity() instanceof TravellerMainActivity) {
                        ((TravellerMainActivity) getActivity()).openChatTab();
                    }
                }),
                new Tile(R.drawable.ic_ai_sparkle, R.string.ix_ai_tools_title, R.string.pb_ai_tools_sub,
                        () -> TravellerNav.push(this, AiToolsFragment.newInstance(null))),
                new Tile(R.drawable.ic_profile_map, R.string.home_tile_trips, R.string.home_tile_trips_desc,
                        () -> TravellerNav.pushSignedIn(this, new TripsFragment())),
                new Tile(R.drawable.ic_tools, R.string.ix_tools_title, R.string.pb_tools_sub,
                        () -> TravellerNav.push(this, new TravelToolsFragment()))));

        section(c, content, R.string.pb_section_book, true, list(
                new Tile(R.drawable.ic_biz_receipt, R.string.home_tile_bookings, R.string.pb_bookings_sub,
                        () -> TravellerNav.pushSignedIn(this, new BookingsFragment())),
                new Tile(R.drawable.ic_ticket, R.string.cd_my_tickets, R.string.pb_tickets_sub,
                        () -> TravellerNav.pushSignedIn(this, new TicketsFragment())),
                new Tile(R.drawable.ic_biz_wallet, R.string.pb_payments_title, R.string.profile_menu_payments_subtitle,
                        () -> TravellerNav.pushSignedIn(this, new PaymentsFragment())),
                new Tile(R.drawable.ic_nav_saved, R.string.ix_profile_saved, R.string.pb_saved_sub,
                        () -> TravellerNav.push(this, new TravellerSavedFragment()))));

        section(c, content, R.string.pb_section_you, true, list(
                new Tile(R.drawable.ic_trophy, R.string.profile_menu_achievements_title,
                        R.string.profile_menu_achievements_subtitle,
                        () -> TravellerNav.push(this, new AchievementsFragment())),
                new Tile(R.drawable.ic_bell, R.string.profile_menu_notifications_title, R.string.pb_notifications_sub,
                        () -> TravellerNav.pushSignedIn(this, NotificationsFragment.newInstance())),
                new Tile(R.drawable.ic_biz_help_circle, R.string.pb_help_title, R.string.profile_menu_help_subtitle,
                        () -> TravellerNav.push(this, HelpCenterFragment.newInstance()))));
    }

    private static int color(@NonNull Context c, @ColorRes int res) {
        return ContextCompat.getColor(c, res);
    }

    @NonNull
    private static GradientDrawable oval(int argb) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(argb);
        return d;
    }

    private void discover(@NonNull String kind) {
        TravellerNav.push(this, DiscoverListFragment.newInstance(kind));
    }

    @NonNull
    private static List<Tile> list(@NonNull Tile... tiles) {
        List<Tile> out = new ArrayList<>(tiles.length);
        java.util.Collections.addAll(out, tiles);
        return out;
    }

    // ------------------------------------------------------------------ AI planner banner

    /** Navy banner that opens the AI itinerary planner. */
    @NonNull
    private View aiPlannerCard(@NonNull Context c) {
        MaterialCardView card = new MaterialCardView(c);
        card.setRadius(UiKit.dp(c, 20));
        card.setCardElevation(0f);
        card.setStrokeWidth(0);
        card.setCardBackgroundColor(color(c, R.color.traveller_navy));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> TravellerNav.push(this, AiToolsFragment.newInstance(AiToolsFragment.TOOL_ITINERARY)));

        FrameLayout frame = new FrameLayout(c);
        ImageView art = new ImageView(c);
        art.setImageResource(R.drawable.bg_explore_map_card);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(art, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = UiKit.dp(c, 16);
        row.setPadding(pad, UiKit.dp(c, 18), pad, UiKit.dp(c, 18));

        FrameLayout badge = new FrameLayout(c);
        badge.setBackground(oval(0x26FFFFFF));
        ImageView sparkle = new ImageView(c);
        sparkle.setImageResource(R.drawable.ic_ai_sparkle);
        sparkle.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        badge.addView(sparkle, new FrameLayout.LayoutParams(UiKit.dp(c, 24), UiKit.dp(c, 24), Gravity.CENTER));
        row.addView(badge, new LinearLayout.LayoutParams(UiKit.dp(c, 48), UiKit.dp(c, 48)));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = UiKit.text(c, getString(R.string.pb_ai_planner_title), 16f, R.color.traveller_card_bg, true);
        title.setTextColor(Color.WHITE);
        TextView sub = UiKit.text(c, getString(R.string.pb_ai_planner_sub), 12.5f, R.color.traveller_card_bg, false);
        sub.setTextColor(0xD9FFFFFF);
        sub.setPadding(0, UiKit.dp(c, 3), 0, 0);
        texts.addView(title);
        texts.addView(sub);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(UiKit.dp(c, 14));
        tlp.setMarginEnd(UiKit.dp(c, 12));
        row.addView(texts, tlp);

        FrameLayout go = new FrameLayout(c);
        go.setBackground(oval(Color.WHITE));
        ImageView arrow = new ImageView(c);
        arrow.setImageResource(R.drawable.ic_chevron_right);
        arrow.setImageTintList(ColorStateList.valueOf(color(c, R.color.traveller_navy)));
        go.addView(arrow, new FrameLayout.LayoutParams(UiKit.dp(c, 18), UiKit.dp(c, 18), Gravity.CENTER));
        row.addView(go, new LinearLayout.LayoutParams(UiKit.dp(c, 36), UiKit.dp(c, 36)));

        frame.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(frame);
        card.setContentDescription(getString(R.string.pb_ai_planner_title));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 4);
        card.setLayoutParams(lp);
        return card;
    }

    // ------------------------------------------------------------------ sections

    /** Section label, then the tiles two to a row; a lone last tile keeps half the width. */
    private void section(@NonNull Context c, @NonNull LinearLayout content, @StringRes int label,
                         boolean spaced, @NonNull List<Tile> tiles) {
        TextView heading = UiKit.groupLabel(c, getString(label), true);
        if (!spaced) {
            ((LinearLayout.LayoutParams) heading.getLayoutParams()).topMargin = UiKit.dp(c, 22);
        }
        content.addView(heading);
        int gap = UiKit.dp(c, 12);
        for (int i = 0; i < tiles.size(); i += COLUMNS) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);
            for (int col = 0; col < COLUMNS; col++) {
                int index = i + col;
                // MATCH_PARENT height inside a WRAP_CONTENT row gives every tile in it the same height.
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                if (col > 0) {
                    lp.setMarginStart(gap);
                }
                View cell = index < tiles.size() ? tile(c, tiles.get(index)) : new View(c);
                row.addView(cell, lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                rlp.topMargin = gap;
            }
            content.addView(row, rlp);
        }
    }

    @NonNull
    private View tile(@NonNull Context c, @NonNull Tile t) {
        MaterialCardView card = new MaterialCardView(c);
        card.setRadius(UiKit.dp(c, 18));
        card.setCardElevation(0f);
        card.setCardBackgroundColor(color(c, R.color.traveller_card_bg));
        card.setStrokeColor(color(c, R.color.traveller_card_stroke));
        card.setStrokeWidth(UiKit.dp(c, 1));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> t.open.run());

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(c, 14);
        box.setPadding(pad, pad, pad, pad);
        box.addView(UiKit.iconCircle(c, t.icon, 40, false));

        TextView title = UiKit.text(c, getString(t.title), 14.5f, R.color.traveller_text_dark, true);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, UiKit.dp(c, 12), 0, 0);
        box.addView(title);

        TextView sub = UiKit.text(c, getString(t.subtitle), 12f, R.color.traveller_text_muted, false);
        sub.setMaxLines(2);
        sub.setMinLines(2);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        sub.setPadding(0, UiKit.dp(c, 3), 0, 0);
        box.addView(sub);

        card.addView(box);
        return card;
    }
}
