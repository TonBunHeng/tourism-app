package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/**
 * Booking form for a place, tour package, tour guide or business — the app's version of the
 * web's BookingEngineModal and the business reservation modal, with the same package tiers,
 * price rules and request fields. A successful booking continues to checkout.
 */
public class BookingFormFragment extends BaseDetailFragment {

    static final String MODE_DESTINATION = "destination";
    static final String MODE_TOUR = "tour";
    static final String MODE_GUIDE = "guide";
    static final String MODE_BUSINESS = "business";

    private static final String ARG_MODE = "mode";
    private static final String ARG_ID = "item_id";
    private static final String ARG_NAME = "name";
    private static final String ARG_PRICE = "price";
    private static final String ARG_BUSINESS_ID = "business_id";
    private static final String ARG_LANGUAGES = "languages";
    private static final String ARG_CATEGORY = "category";
    private static final String ARG_IMAGE = "image";

    private static final String[] DEFAULT_LANGUAGES = {
            "English", "Khmer", "French", "Mandarin", "Japanese", "German", "Spanish"
    };

    /** A bookable tier/service/unit and how it is priced. */
    private static final class Option {
        final String value;
        /** Tier or unit name, e.g. "Guided visit". */
        final String name;
        /** Price with its unit, e.g. "$52/guest", or "Free"; empty when unpriced. */
        final String price;
        /** "Name — price", for the choice sheet and accessibility. */
        final String label;
        final double unitPrice;
        /** Inventory field to send (room_id, vehicle_id, ...) or null. */
        @Nullable
        final String inventoryField;
        final long inventoryId;
        final long serviceId;

        Option(String value, String name, String price, double unitPrice, @Nullable String inventoryField,
               long inventoryId, long serviceId) {
            this.value = value;
            this.name = name;
            this.price = price;
            this.label = price.isEmpty() ? name : name + " — " + price;
            this.unitPrice = unitPrice;
            this.inventoryField = inventoryField;
            this.inventoryId = inventoryId;
            this.serviceId = serviceId;
        }
    }

    private String mode;
    /** For businesses: hotel, restaurant, tour, transport or attraction. */
    private String businessType = "restaurant";
    private final List<Option> options = new ArrayList<>();
    private int selectedOption;
    private String bookingDate = Pickers.today();
    private String checkOutDate = Pickers.plusDays(Pickers.today(), 1);
    private String bookingTime = "10:00";
    private int guests = 1;
    private int days = 2;
    private int units = 1;
    private String language = "English";
    private boolean optionsReady;

    private TextView totalView;
    @Nullable
    private TextView nightsView;
    private TextView breakdownView;
    private EditText etName;
    private EditText etPhone;
    private EditText etEmail;
    private EditText etNotes;
    private EditText etPickup;
    private EditText etDropoff;
    private boolean submitting;

    @NonNull
    public static BookingFormFragment forPlace(long placeId, @NonNull String name, double entryFee, @Nullable String image) {
        return create(MODE_DESTINATION, placeId, name, entryFee, 0, null, null, image);
    }

    @NonNull
    public static BookingFormFragment forTour(@NonNull JsonObject tour) {
        return create(MODE_TOUR, Json.id(tour), Json.str(tour, "title", "name"), Json.num(tour, "price"),
                Json.id(tour, "business_id"), null, null, Json.str(tour, "image", "image_url"));
    }

    @NonNull
    public static BookingFormFragment forGuide(@NonNull JsonObject guide) {
        return create(MODE_GUIDE, Json.id(guide), Json.str(guide, "name"), Json.num(guide, "daily_rate"),
                Json.id(guide, "business_id"), new ArrayList<>(Json.strings(guide, "languages")), null,
                Json.str(guide, "avatar"));
    }

    @NonNull
    public static BookingFormFragment forBusiness(long businessId, @NonNull String name, @Nullable String category,
                                                  @Nullable String image) {
        return create(MODE_BUSINESS, businessId, name, 0, businessId, null, category, image);
    }

    private static BookingFormFragment create(String mode, long id, String name, double price, long businessId,
                                              @Nullable ArrayList<String> languages, @Nullable String category,
                                              @Nullable String image) {
        Bundle args = new Bundle();
        args.putString(ARG_MODE, mode);
        args.putLong(ARG_ID, id);
        args.putString(ARG_NAME, name);
        args.putDouble(ARG_PRICE, price);
        args.putLong(ARG_BUSINESS_ID, businessId);
        args.putStringArrayList(ARG_LANGUAGES, languages);
        args.putString(ARG_CATEGORY, category);
        args.putString(ARG_IMAGE, image);
        BookingFormFragment f = new BookingFormFragment();
        f.setArguments(args);
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.bk_form_title);
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    private Bundle args() {
        return getArguments() != null ? getArguments() : new Bundle();
    }

    @Override
    protected void load() {
        mode = args().getString(ARG_MODE, MODE_DESTINATION);
        setHeaderSubtitle(args().getString(ARG_NAME));
        List<String> langs = languages();
        if (!langs.isEmpty()) {
            language = langs.contains("English") ? "English" : langs.get(0);
        }
        if (MODE_BUSINESS.equals(mode)) {
            businessType = businessTypeFor(args().getString(ARG_CATEGORY));
            loadBusinessInventory();
        } else {
            buildStaticOptions();
            optionsReady = true;
            render();
        }
    }

    // region Options

    private void buildStaticOptions() {
        options.clear();
        double price = args().getDouble(ARG_PRICE, 0);
        if (MODE_DESTINATION.equals(mode)) {
            if (price > 0) {
                options.add(tier("entrance_pass", R.string.bk_tier_entrance, price, R.string.bk_per_guest));
            }
            options.add(tier("guided_visit", R.string.bk_tier_guided, price + 15, R.string.bk_per_guest));
            options.add(tier("cultural_tour", R.string.bk_tier_cultural, price + 28, R.string.bk_per_guest));
            options.add(tier("vip_tour", R.string.bk_tier_vip, price + 48, R.string.bk_per_guest));
        } else if (MODE_TOUR.equals(mode)) {
            double base = price > 0 ? price : 35;
            options.add(tier("standard", R.string.bk_tier_tour_standard, base, R.string.bk_per_guest));
            options.add(tier("private", R.string.bk_tier_tour_private, base + 25, R.string.bk_per_guest));
            options.add(tier("vip", R.string.bk_tier_tour_vip, base + 50, R.string.bk_per_guest));
        } else if (MODE_GUIDE.equals(mode)) {
            double rate = price > 0 ? price : 38;
            double half = Math.round(rate * 0.6 * 100) / 100.0;
            options.add(tier("full_day", R.string.bk_tier_guide_full, rate, R.string.bk_per_day));
            options.add(tier("half_day", R.string.bk_tier_guide_half, half, R.string.bk_per_session));
            options.add(tier("multi_day", R.string.bk_tier_guide_multi, rate, R.string.bk_per_day));
        }
    }

    private Option tier(String value, int labelRes, double unit, int perRes) {
        return new Option(value, getString(labelRes), Json.money(unit, "USD") + getString(perRes), unit, null, 0, 0);
    }

    private void loadBusinessInventory() {
        showLoading(true);
        long businessId = args().getLong(ARG_ID);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getBusinessInventory(businessId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                buildBusinessOptions(JsonCall.dataObject(body));
                optionsReady = true;
                render();
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                buildBusinessOptions(null);
                optionsReady = true;
                render();
            }
        });
    }

    private void buildBusinessOptions(@Nullable JsonObject inventory) {
        options.clear();
        switch (businessType) {
            case "hotel":
                for (JsonObject room : Json.list(inventory, "rooms")) {
                    double rate = Json.num(room, "price_per_night", "price", "base_price");
                    String name = Json.str(room, "name", "room_type", "type");
                    options.add(new Option("room", name, Json.money(rate > 0 ? rate : 85, "USD")
                            + getString(R.string.bk_per_night), rate > 0 ? rate : 85, "room_id", Json.id(room), 0));
                }
                break;
            case "transport":
                for (JsonObject vehicle : Json.list(inventory, "vehicles")) {
                    double rate = Json.num(vehicle, "base_rate", "price");
                    String name = Json.str(vehicle, "name", "vehicle_type", "model", "type");
                    options.add(new Option("vehicle", name, Json.money(rate > 0 ? rate : 25, "USD")
                            + getString(R.string.bk_per_trip), rate > 0 ? rate : 25, "vehicle_id", Json.id(vehicle), 0));
                }
                break;
            case "attraction":
                for (JsonObject ticket : Json.list(inventory, "tickets")) {
                    double price = Json.num(ticket, "price");
                    String name = Json.str(ticket, "name", "ticket_type", "type");
                    options.add(new Option("ticket", name, Json.money(price > 0 ? price : 20, "USD")
                            + getString(R.string.bk_per_ticket), price > 0 ? price : 20, "ticket_id", Json.id(ticket), 0));
                }
                break;
            default:
                break;
        }
        if (options.isEmpty()) {
            for (JsonObject service : Json.list(inventory, "services")) {
                double price = Json.num(service, "price");
                String priceText = price > 0
                        ? Json.money(price, Json.str(service, "currency")) + perUnitForBusiness()
                        : getString(R.string.bk_free);
                options.add(new Option("service", Json.str(service, "name"), priceText, price, null, 0, Json.id(service)));
            }
        }
        if (options.isEmpty()) {
            double fallback;
            switch (businessType) {
                case "hotel": fallback = 85; break;
                case "tour": fallback = 35; break;
                case "transport": fallback = 25; break;
                case "attraction": fallback = 20; break;
                default: fallback = 0; break;
            }
            options.add(new Option("standard", getString(R.string.bk_tier_standard_reservation),
                    fallback > 0 ? Json.money(fallback, "USD") + perUnitForBusiness() : "",
                    fallback, null, 0, 0));
        }
    }

    private String perUnitForBusiness() {
        switch (businessType) {
            case "hotel": return getString(R.string.bk_per_night);
            case "transport": return getString(R.string.bk_per_trip);
            case "attraction": return getString(R.string.bk_per_ticket);
            default: return getString(R.string.bk_per_guest);
        }
    }

    /** Same keyword mapping as the web's BusinessDetails getCategoryType(). */
    @NonNull
    static String businessTypeFor(@Nullable String category) {
        String c = category == null ? "" : category.toLowerCase(Locale.US);
        if (containsAny(c, "hotel", "resort", "accommodation", "stay", "guesthouse", "villa")) {
            return "hotel";
        }
        if (containsAny(c, "restaurant", "cafe", "dining", "food", "bistro", "eatery")) {
            return "restaurant";
        }
        if (containsAny(c, "tour", "guide", "adventure", "package", "trip")) {
            return "tour";
        }
        if (containsAny(c, "transport", "driver", "car", "taxi", "vehicle", "rental")) {
            return "transport";
        }
        if (containsAny(c, "attraction", "ticket", "temple", "museum", "park", "monument")) {
            return "attraction";
        }
        return "restaurant";
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) {
                return true;
            }
        }
        return false;
    }

    // endregion

    // region Rendering

    private void render() {
        content.removeAllViews();
        if (!optionsReady) {
            return;
        }
        Context c = requireContext();
        setHeaderSubtitle(null);
        nightsView = null;

        content.addView(headerCard(c));

        content.addView(UiKit.groupLabel(c, getString(optionLabel()), true));
        content.addView(optionList(c));

        boolean hotel = MODE_BUSINESS.equals(mode) && "hotel".equals(businessType);
        content.addView(UiKit.groupLabel(c, getString(hotel ? R.string.ix_bk_stay : R.string.ix_bk_when), true));
        content.addView(hotel ? stayTiles(c) : whenTiles(c));
        if (hotel) {
            nightsView = UiKit.text(c, "", 12.5f, R.color.traveller_text_hint, false);
            nightsView.setPadding(UiKit.dp(c, 4), UiKit.dp(c, 8), 0, 0);
            content.addView(nightsView);
        }

        content.addView(UiKit.groupLabel(c, getString(R.string.ix_bk_party), true));
        LinearLayout party = UiKit.groupCard(c);
        if (hotel) {
            addStepper(party, R.drawable.ic_biz_store, getString(R.string.bk_rooms), units, 1, 10, v -> {
                units = v;
                updateTotal();
            });
        }
        addStepper(party, R.drawable.ic_biz_group, getString(R.string.bk_guests), guests, 1, 50, v -> {
            guests = v;
            updateTotal();
        });
        if (MODE_GUIDE.equals(mode) && "multi_day".equals(options.get(selectedOption).value)) {
            addStepper(party, R.drawable.ic_calendar, getString(R.string.bk_days), days, 1, 30, v -> {
                days = v;
                updateTotal();
            });
        }
        if (MODE_BUSINESS.equals(mode) && "attraction".equals(businessType)) {
            addStepper(party, R.drawable.ic_biz_receipt, getString(R.string.bk_tickets), units, 1, 50, v -> {
                units = v;
                updateTotal();
            });
        }
        if (MODE_GUIDE.equals(mode) || MODE_TOUR.equals(mode)
                || (MODE_BUSINESS.equals(mode) && "tour".equals(businessType))) {
            party.addView(UiKit.groupDivider(c));
            LinearLayout row = UiKit.iconRow(c, R.drawable.ic_profile_globe, getString(R.string.bk_language), null, false);
            TextView value = UiKit.text(c, language, 14f, R.color.traveller_navy, true);
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            vlp.setMarginEnd(UiKit.dp(c, 6));
            row.addView(value, vlp);
            row.addView(UiKit.chevron(c));
            UiKit.makeTappable(row, v -> chooseLanguage(value));
            party.addView(row);
        }
        content.addView(party);

        if (MODE_BUSINESS.equals(mode) && "transport".equals(businessType)) {
            content.addView(UiKit.groupLabel(c, getString(R.string.ix_bk_route), true));
            LinearLayout route = formCard(c);
            route.addView(fieldLabel(c, getString(R.string.bk_pickup), true));
            etPickup = UiKit.input(c, getString(R.string.bk_pickup_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            route.addView(etPickup);
            route.addView(fieldLabel(c, getString(R.string.bk_dropoff), false));
            etDropoff = UiKit.input(c, getString(R.string.bk_dropoff_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            route.addView(etDropoff);
            content.addView(route);
        }

        content.addView(UiKit.groupLabel(c, getString(R.string.bk_section_contact), true));
        LinearLayout contact = formCard(c);
        User user = SessionManager.getInstance(c).getUser();
        contact.addView(fieldLabel(c, getString(R.string.common_label_name), true));
        etName = UiKit.input(c, getString(R.string.bk_name_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        contact.addView(etName);
        contact.addView(fieldLabel(c, getString(R.string.common_label_phone), false));
        etPhone = UiKit.input(c, getString(R.string.bk_phone_hint), InputType.TYPE_CLASS_PHONE);
        contact.addView(etPhone);
        contact.addView(fieldLabel(c, getString(R.string.common_label_email), false));
        etEmail = UiKit.input(c, getString(R.string.bk_email_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        contact.addView(etEmail);
        if (user != null) {
            etName.setText(user.getName());
            etPhone.setText(user.getPhone());
            etEmail.setText(user.getEmail());
        }
        contact.addView(fieldLabel(c, getString(R.string.bk_notes), false));
        etNotes = UiKit.input(c, getString(R.string.bk_notes_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etNotes.setMinLines(2);
        etNotes.setGravity(Gravity.TOP | Gravity.START);
        contact.addView(etNotes);
        content.addView(contact);

        content.addView(UiKit.groupLabel(c, getString(R.string.bk_section_total), true));
        content.addView(totalCard(c));

        updateTotal();
    }

    /** Photo (when there is one), what kind of booking this is, and the name. */
    private View headerCard(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int pad = UiKit.dp(c, 14);
        card.setPadding(pad, pad, UiKit.dp(c, 16), pad);
        String image = args().getString(ARG_IMAGE);
        if (image != null && !image.isEmpty()) {
            ImageView thumb = new ImageView(c);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackgroundResource(R.drawable.bg_shimmer_image_placeholder);
            thumb.setClipToOutline(true);
            thumb.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), UiKit.dp(c, 14));
                }
            });
            UiKit.loadImage(thumb, image);
            thumb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.addView(thumb, new LinearLayout.LayoutParams(UiKit.dp(c, 72), UiKit.dp(c, 72)));
        } else {
            card.addView(UiKit.iconCircle(c, modeIcon(), 52, false));
        }
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView kicker = UiKit.text(c, getString(modeLabel()), 11f, R.color.traveller_navy, true);
        kicker.setAllCaps(true);
        kicker.setLetterSpacing(0.06f);
        texts.addView(kicker);
        TextView name = UiKit.text(c, args().getString(ARG_NAME, ""), 17f, R.color.traveller_text_dark, true);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, UiKit.dp(c, 3), 0, 0);
        texts.addView(name);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(UiKit.dp(c, 14));
        card.addView(texts, tlp);
        return card;
    }

    private int modeIcon() {
        switch (mode) {
            case MODE_GUIDE: return R.drawable.ic_nav_profile;
            case MODE_TOUR: return R.drawable.ic_compass;
            case MODE_BUSINESS: return R.drawable.ic_biz_store;
            default: return R.drawable.ic_location_pin;
        }
    }

    /** Every option as a card: name, price on the right, the chosen one outlined and ticked. */
    private View optionList(Context c) {
        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        for (int i = 0; i < options.size(); i++) {
            int index = i;
            Option o = options.get(i);
            boolean selected = i == selectedOption;
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int pad = UiKit.dp(c, 16);
            row.setPadding(pad, UiKit.dp(c, 14), pad, UiKit.dp(c, 14));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(UiKit.dp(c, 16));
            bg.setColor(ContextCompat.getColor(c, R.color.traveller_card_bg));
            bg.setStroke(UiKit.dp(c, selected ? 2 : 1),
                    ContextCompat.getColor(c, selected ? R.color.traveller_navy : R.color.traveller_card_stroke));
            row.setBackground(bg);

            ImageView mark = new ImageView(c);
            if (selected) {
                mark.setImageResource(R.drawable.ic_biz_check_circle);
                mark.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
            } else {
                GradientDrawable ring = new GradientDrawable();
                ring.setShape(GradientDrawable.OVAL);
                ring.setStroke(UiKit.dp(c, 2), ContextCompat.getColor(c, R.color.traveller_card_stroke));
                mark.setBackground(ring);
            }
            row.addView(mark, new LinearLayout.LayoutParams(UiKit.dp(c, 22), UiKit.dp(c, 22)));

            TextView name = UiKit.text(c, o.name, 14.5f, R.color.traveller_text_dark, true);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.setMarginStart(UiKit.dp(c, 12));
            nlp.setMarginEnd(UiKit.dp(c, 10));
            row.addView(name, nlp);
            if (!o.price.isEmpty()) {
                row.addView(UiKit.text(c, o.price, 14f, selected ? R.color.traveller_navy : R.color.traveller_text_hint, true));
            }

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                lp.topMargin = UiKit.dp(c, 10);
            }
            row.setLayoutParams(lp);
            row.setForeground(ripple(c));
            row.setContentDescription(o.label);
            ViewCompat.setStateDescription(row, getString(selected ? R.string.ix_selected : R.string.ix_not_selected));
            row.setOnClickListener(v -> selectOption(index));
            list.addView(row);
        }
        return list;
    }

    private void selectOption(int index) {
        if (index == selectedOption) {
            return;
        }
        selectedOption = index;
        // Rebuilding keeps typed contact details: the fields are re-filled from what was entered.
        String[] typed = snapshotFields();
        render();
        restoreFields(typed);
    }

    private String[] snapshotFields() {
        return new String[]{text(etName), text(etPhone), text(etEmail), text(etNotes), text(etPickup), text(etDropoff)};
    }

    private void restoreFields(String[] t) {
        EditText[] fields = {etName, etPhone, etEmail, etNotes, etPickup, etDropoff};
        for (int i = 0; i < fields.length; i++) {
            if (fields[i] != null && t[i] != null) {
                fields[i].setText(t[i]);
            }
        }
    }

    @Nullable
    private static String text(@Nullable EditText e) {
        return e == null ? null : e.getText().toString();
    }

    /** Date and time side by side; each opens its picker. */
    private View whenTiles(Context c) {
        LinearLayout row = tileRow(c);
        TextView[] date = new TextView[1];
        TextView[] time = new TextView[1];
        row.addView(tile(c, R.drawable.ic_calendar, getString(R.string.bk_date), dayLabel(bookingDate), date, v ->
                Pickers.pickDate(this, getString(R.string.bk_date), bookingDate, true, iso -> {
                    bookingDate = iso;
                    date[0].setText(dayLabel(iso));
                })), weight(c, false));
        row.addView(tile(c, R.drawable.ic_biz_clock, getString(R.string.bk_time), DateText.dayAndTime(c, null, bookingTime), time, v ->
                Pickers.pickTime(this, getString(R.string.bk_time), bookingTime, hm -> {
                    bookingTime = hm;
                    time[0].setText(DateText.dayAndTime(requireContext(), null, hm));
                })), weight(c, true));
        return row;
    }

    /** Check-in and check-out side by side; check-out is kept after check-in. */
    private View stayTiles(Context c) {
        LinearLayout row = tileRow(c);
        TextView[] in = new TextView[1];
        TextView[] out = new TextView[1];
        row.addView(tile(c, R.drawable.ic_calendar, getString(R.string.bk_check_in), dayLabel(bookingDate), in, v ->
                Pickers.pickDate(this, getString(R.string.bk_check_in), bookingDate, true, iso -> {
                    bookingDate = iso;
                    in[0].setText(dayLabel(iso));
                    if (Pickers.nightsBetween(bookingDate, checkOutDate) < 1 || checkOutDate.compareTo(bookingDate) <= 0) {
                        checkOutDate = Pickers.plusDays(iso, 1);
                        out[0].setText(dayLabel(checkOutDate));
                    }
                    updateTotal();
                })), weight(c, false));
        row.addView(tile(c, R.drawable.ic_calendar, getString(R.string.bk_check_out), dayLabel(checkOutDate), out, v ->
                Pickers.pickDate(this, getString(R.string.bk_check_out), checkOutDate, true, iso -> {
                    if (iso.compareTo(bookingDate) <= 0) {
                        ActionMessage.showWarning(this, getString(R.string.bk_error_checkout_after_checkin));
                        return;
                    }
                    checkOutDate = iso;
                    out[0].setText(dayLabel(iso));
                    updateTotal();
                })), weight(c, true));
        return row;
    }

    private String dayLabel(String iso) {
        return DateText.dayAndTime(requireContext(), iso, null);
    }

    private LinearLayout tileRow(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private LinearLayout.LayoutParams weight(Context c, boolean second) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (second) {
            lp.setMarginStart(UiKit.dp(c, 10));
        }
        return lp;
    }

    /** White card: small icon and label over the value, with a pencil hint that it can change. */
    private View tile(Context c, int icon, String label, String value, TextView[] valueOut, View.OnClickListener onClick) {
        LinearLayout tile = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 14);
        tile.setPadding(pad, pad, pad, pad);
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        head.addView(iv, new LinearLayout.LayoutParams(UiKit.dp(c, 16), UiKit.dp(c, 16)));
        TextView l = UiKit.text(c, label, 12f, R.color.traveller_text_hint, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.setMarginStart(UiKit.dp(c, 6));
        head.addView(l, llp);
        ImageView edit = new ImageView(c);
        edit.setImageResource(R.drawable.ic_chat_edit);
        edit.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_hint)));
        head.addView(edit, new LinearLayout.LayoutParams(UiKit.dp(c, 14), UiKit.dp(c, 14)));
        tile.addView(head);
        TextView v = UiKit.text(c, value, 15.5f, R.color.traveller_text_dark, true);
        v.setPadding(0, UiKit.dp(c, 8), 0, 0);
        tile.addView(v);
        valueOut[0] = v;
        tile.setForeground(ripple(c));
        tile.setOnClickListener(onClick);
        return tile;
    }

    private interface OnValue {
        void onValue(int value);
    }

    /** Icon, label, then round [−] n [+]; a button fades at its limit. */
    private void addStepper(LinearLayout card, int icon, String label, int initial, int min, int max, OnValue listener) {
        Context c = card.getContext();
        if (card.getChildCount() > 0) {
            card.addView(UiKit.groupDivider(c));
        }
        LinearLayout row = UiKit.iconRow(c, icon, label, null, false);
        TextView minus = stepButton(c, "−");
        TextView value = UiKit.text(c, String.format(Locale.getDefault(), "%d", initial), 16f, R.color.traveller_text_dark, true);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(UiKit.dp(c, 40));
        TextView plus = stepButton(c, "+");
        int[] current = {initial};
        minus.setContentDescription(getString(R.string.bk_cd_decrease, label));
        plus.setContentDescription(getString(R.string.bk_cd_increase, label));
        Runnable refresh = () -> {
            value.setText(String.format(Locale.getDefault(), "%d", current[0]));
            minus.setAlpha(current[0] > min ? 1f : 0.35f);
            plus.setAlpha(current[0] < max ? 1f : 0.35f);
        };
        minus.setOnClickListener(v -> {
            if (current[0] > min) {
                current[0]--;
                refresh.run();
                listener.onValue(current[0]);
            }
        });
        plus.setOnClickListener(v -> {
            if (current[0] < max) {
                current[0]++;
                refresh.run();
                listener.onValue(current[0]);
            }
        });
        refresh.run();
        row.addView(minus);
        row.addView(value);
        row.addView(plus);
        card.addView(row);
    }

    private TextView stepButton(Context c, String symbol) {
        TextView b = UiKit.text(c, symbol, 18f, R.color.traveller_navy, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(ContextCompat.getColor(c, R.color.traveller_card_bg));
        ring.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.traveller_card_stroke));
        b.setBackground(ring);
        int size = UiKit.dp(c, 36);
        b.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        b.setForeground(ripple(c));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    /** Padded white card for text fields. */
    private LinearLayout formCard(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 16);
        card.setPadding(pad, UiKit.dp(c, 4), pad, UiKit.dp(c, 16));
        return card;
    }

    private TextView fieldLabel(Context c, String text, boolean first) {
        TextView l = UiKit.text(c, text, 12.5f, R.color.traveller_text_hint, true);
        l.setPadding(UiKit.dp(c, 2), UiKit.dp(c, first ? 12 : 14), 0, UiKit.dp(c, 6));
        return l;
    }

    /** How the total is worked out, the total, and where payment happens. */
    private View totalCard(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 16);
        card.setPadding(pad, UiKit.dp(c, 14), pad, UiKit.dp(c, 14));
        LinearLayout line = new LinearLayout(c);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        breakdownView = UiKit.text(c, "", 13.5f, R.color.traveller_text_hint, false);
        line.addView(breakdownView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(line);
        View rule = new View(c);
        rule.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1));
        rlp.topMargin = UiKit.dp(c, 12);
        rlp.bottomMargin = UiKit.dp(c, 12);
        card.addView(rule, rlp);
        LinearLayout totalRow = new LinearLayout(c);
        totalRow.setOrientation(LinearLayout.HORIZONTAL);
        totalRow.setGravity(Gravity.CENTER_VERTICAL);
        totalRow.addView(UiKit.text(c, getString(R.string.bk_section_total), 15f, R.color.traveller_text_dark, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        totalView = UiKit.text(c, "", 22f, R.color.traveller_navy, true);
        totalRow.addView(totalView);
        card.addView(totalRow);
        LinearLayout noteRow = new LinearLayout(c);
        noteRow.setOrientation(LinearLayout.HORIZONTAL);
        noteRow.setGravity(Gravity.CENTER_VERTICAL);
        noteRow.setPadding(0, UiKit.dp(c, 12), 0, 0);
        ImageView shield = new ImageView(c);
        shield.setImageResource(R.drawable.ic_profile_shield);
        shield.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_hint)));
        noteRow.addView(shield, new LinearLayout.LayoutParams(UiKit.dp(c, 14), UiKit.dp(c, 14)));
        TextView note = UiKit.text(c, getString(R.string.bk_total_note), 12f, R.color.traveller_text_hint, false);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.setMarginStart(UiKit.dp(c, 6));
        noteRow.addView(note, nlp);
        card.addView(noteRow);
        return card;
    }

    @Nullable
    private static android.graphics.drawable.Drawable ripple(Context c) {
        android.util.TypedValue tv = new android.util.TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        return ContextCompat.getDrawable(c, tv.resourceId);
    }

    private void chooseLanguage(TextView selector) {
        List<String> langs = languages();
        String[] labels = langs.toArray(new String[0]);
        int selected = Math.max(0, langs.indexOf(language));
        ModernDialog.showSingleChoiceSheet(requireContext(), getString(R.string.bk_language),
                getString(R.string.bk_language_subtitle), labels, null, selected, index -> {
                    language = labels[index];
                    selector.setText(language);
                });
    }

    private List<String> languages() {
        ArrayList<String> fromArgs = args().getStringArrayList(ARG_LANGUAGES);
        if (fromArgs != null && !fromArgs.isEmpty()) {
            return fromArgs;
        }
        List<String> list = new ArrayList<>();
        java.util.Collections.addAll(list, DEFAULT_LANGUAGES);
        return list;
    }

    private int modeLabel() {
        switch (mode) {
            case MODE_TOUR: return R.string.bk_mode_tour;
            case MODE_GUIDE: return R.string.bk_mode_guide;
            case MODE_BUSINESS: return R.string.bk_mode_business;
            default: return R.string.bk_mode_destination;
        }
    }

    private int optionLabel() {
        switch (mode) {
            case MODE_TOUR: return R.string.bk_option_tour;
            case MODE_GUIDE: return R.string.bk_option_guide;
            case MODE_BUSINESS: return R.string.bk_option_business;
            default: return R.string.bk_option_destination;
        }
    }

    // endregion

    // region Pricing and submit

    private double total() {
        Option o = options.get(selectedOption);
        double unit = o.unitPrice;
        double t;
        if (MODE_GUIDE.equals(mode)) {
            t = unit * ("multi_day".equals(o.value) ? days : 1);
        } else if (MODE_BUSINESS.equals(mode)) {
            switch (businessType) {
                case "hotel":
                    t = unit * Pickers.nightsBetween(bookingDate, checkOutDate) * units;
                    break;
                case "transport":
                    t = unit;
                    break;
                case "attraction":
                    t = unit * units;
                    break;
                default:
                    t = unit * guests;
                    break;
            }
        } else {
            t = unit * guests;
        }
        return Math.round(t * 100) / 100.0;
    }

    private String breakdown() {
        Option o = options.get(selectedOption);
        String unit = Json.money(o.unitPrice, "USD");
        if (MODE_GUIDE.equals(mode)) {
            if ("multi_day".equals(o.value)) {
                return getString(R.string.bk_breakdown_days, unit, days, guests);
            }
            return getString(R.string.bk_breakdown_session, unit, guests);
        }
        if (MODE_BUSINESS.equals(mode)) {
            switch (businessType) {
                case "hotel":
                    return getString(R.string.bk_breakdown_nights, unit, Pickers.nightsBetween(bookingDate, checkOutDate), units);
                case "transport":
                    return getString(R.string.bk_breakdown_flat, unit);
                case "attraction":
                    return getString(R.string.bk_breakdown_tickets, unit, units);
                default:
                    break;
            }
        }
        return getString(R.string.bk_breakdown_guests, unit, guests);
    }

    private void updateTotal() {
        if (totalView == null || options.isEmpty()) {
            return;
        }
        double total = total();
        totalView.setText(Json.money(total, "USD"));
        if (nightsView != null) {
            int nights = Pickers.nightsBetween(bookingDate, checkOutDate);
            nightsView.setText(nights == 1 ? getString(R.string.ix_bk_one_night)
                    : getString(R.string.ix_bk_nights, nights));
        }
        breakdownView.setText(breakdown());
        setPrimary(getString(R.string.bk_confirm_button, Json.money(total, "USD")), v -> submit());
    }

    private void submit() {
        if (submitting) {
            return;
        }
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        // Transport bookings need a real route: the fields sit above the contact card, so check them first.
        boolean needsRoute = MODE_BUSINESS.equals(mode) && "transport".equals(businessType)
                && etPickup != null && etDropoff != null;
        if (needsRoute && etPickup.getText().toString().trim().isEmpty()) {
            etPickup.setError(getString(R.string.parity_error_required));
            etPickup.requestFocus();
            return;
        }
        if (needsRoute && etDropoff.getText().toString().trim().isEmpty()) {
            etDropoff.setError(getString(R.string.parity_error_required));
            etDropoff.requestFocus();
            return;
        }
        if (name.isEmpty()) {
            etName.setError(getString(R.string.parity_error_required));
            etName.requestFocus();
            return;
        }
        if (phone.isEmpty()) {
            etPhone.setError(getString(R.string.parity_error_required));
            etPhone.requestFocus();
            return;
        }
        if (!email.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.auth_error_email_invalid));
            etEmail.requestFocus();
            return;
        }
        KeyboardUtils.hideKeyboard(etName);

        Option o = options.get(selectedOption);
        double total = total();
        String notes = etNotes.getText().toString().trim();
        JsonObject body = new JsonObject();
        body.addProperty("customer_name", name);
        body.addProperty("customer_phone", phone);
        if (!email.isEmpty()) {
            body.addProperty("customer_email", email);
        }
        body.addProperty("booking_time", bookingTime);
        body.addProperty("number_of_guests", guests);
        body.addProperty("guests_count", guests);
        if (!notes.isEmpty()) {
            body.addProperty("special_requests", notes);
        }
        body.addProperty("total_price", total);
        body.addProperty("total_amount", total);
        body.addProperty("currency", "USD");

        long itemId = args().getLong(ARG_ID);
        long businessId = args().getLong(ARG_BUSINESS_ID);
        Call<JsonObject> call;
        if (MODE_BUSINESS.equals(mode)) {
            body.addProperty("business_id", itemId);
            body.addProperty("booking_type", businessType);
            if (o.serviceId > 0) {
                body.addProperty("service_id", o.serviceId);
            }
            if (o.inventoryField != null && o.inventoryId > 0) {
                body.addProperty(o.inventoryField, o.inventoryId);
            }
            boolean hotel = "hotel".equals(businessType);
            body.addProperty("booking_date", bookingDate);
            if (hotel) {
                body.addProperty("check_in_date", bookingDate);
                body.addProperty("check_out_date", checkOutDate);
            }
            body.addProperty("unit_count", hotel || "attraction".equals(businessType) ? units : 1);
            if ("transport".equals(businessType)) {
                // Both are required (checked above), so only what the traveller typed is sent.
                body.addProperty("pickup_location", etPickup.getText().toString().trim());
                body.addProperty("dropoff_location", etDropoff.getText().toString().trim());
            }
            if ("tour".equals(businessType)) {
                body.addProperty("preferred_language", language);
            }
            call = ApiClient.getTravelApi().createBusinessBooking(itemId, body);
        } else {
            body.addProperty("booking_type", mode);
            if (businessId > 0) {
                body.addProperty("business_id", businessId);
            }
            body.addProperty(MODE_DESTINATION.equals(mode) ? "place_id" : MODE_TOUR.equals(mode) ? "tour_id" : "guide_id", itemId);
            body.addProperty("package_tier", o.value);
            if (!MODE_DESTINATION.equals(mode)) {
                body.addProperty("preferred_language", language);
            }
            body.addProperty("booking_date", bookingDate);
            body.addProperty("unit_count", MODE_GUIDE.equals(mode) && "multi_day".equals(o.value) ? days : 1);
            call = ApiClient.getTravelApi().createBooking(body);
        }

        submitting = true;
        setBusy(true);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                submitting = false;
                setBusy(false);
                JsonObject data = JsonCall.dataObject(response);
                JsonObject booking = Json.obj(data, "booking");
                if (booking == null) {
                    booking = data;
                }
                long bookingId = Json.id(booking);
                String reference = Json.str(booking, "booking_reference");
                ActionMessage.showSuccess(BookingFormFragment.this, getString(R.string.bk_created_title),
                        getString(R.string.bk_created_message, reference.isEmpty() ? "—" : reference));
                if (bookingId <= 0) {
                    goBack();
                } else if (total > 0) {
                    TravellerNav.replaceCurrent(BookingFormFragment.this, CheckoutFragment.newInstance(bookingId));
                } else {
                    TravellerNav.replaceCurrent(BookingFormFragment.this, BookingDetailFragment.newInstance(bookingId));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                submitting = false;
                setBusy(false);
                ActionMessage.showError(BookingFormFragment.this, getString(R.string.bk_error_title), message);
            }
        });
    }

    // endregion
}
