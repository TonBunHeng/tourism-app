package com.example.smarttourismapp.ui.traveller.booking;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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
        final String label;
        final double unitPrice;
        /** Inventory field to send (room_id, vehicle_id, ...) or null. */
        @Nullable
        final String inventoryField;
        final long inventoryId;
        final long serviceId;

        Option(String value, String label, double unitPrice, @Nullable String inventoryField, long inventoryId, long serviceId) {
            this.value = value;
            this.label = label;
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
        String label = getString(labelRes) + " — " + Json.money(unit, "USD") + getString(perRes);
        return new Option(value, label, unit, null, 0, 0);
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
                    options.add(new Option("room", name + " — " + Json.money(rate > 0 ? rate : 85, "USD")
                            + getString(R.string.bk_per_night), rate > 0 ? rate : 85, "room_id", Json.id(room), 0));
                }
                break;
            case "transport":
                for (JsonObject vehicle : Json.list(inventory, "vehicles")) {
                    double rate = Json.num(vehicle, "base_rate", "price");
                    String name = Json.str(vehicle, "name", "vehicle_type", "model", "type");
                    options.add(new Option("vehicle", name + " — " + Json.money(rate > 0 ? rate : 25, "USD")
                            + getString(R.string.bk_per_trip), rate > 0 ? rate : 25, "vehicle_id", Json.id(vehicle), 0));
                }
                break;
            case "attraction":
                for (JsonObject ticket : Json.list(inventory, "tickets")) {
                    double price = Json.num(ticket, "price");
                    String name = Json.str(ticket, "name", "ticket_type", "type");
                    options.add(new Option("ticket", name + " — " + Json.money(price > 0 ? price : 20, "USD")
                            + getString(R.string.bk_per_ticket), price > 0 ? price : 20, "ticket_id", Json.id(ticket), 0));
                }
                break;
            default:
                break;
        }
        if (options.isEmpty()) {
            for (JsonObject service : Json.list(inventory, "services")) {
                double price = Json.num(service, "price");
                String label = Json.str(service, "name") + (price > 0
                        ? " — " + Json.money(price, Json.str(service, "currency")) + perUnitForBusiness()
                        : " — " + getString(R.string.bk_free));
                options.add(new Option("service", label, price, null, 0, Json.id(service)));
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
            options.add(new Option("standard", getString(R.string.bk_tier_standard_reservation)
                    + (fallback > 0 ? " — " + Json.money(fallback, "USD") + perUnitForBusiness() : ""),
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
        android.content.Context c = requireContext();

        LinearLayout summary = UiKit.card(c);
        summary.addView(UiKit.title(c, args().getString(ARG_NAME)));
        summary.addView(UiKit.caption(c, getString(modeLabel())));
        content.addView(summary);

        LinearLayout details = UiKit.card(c);
        details.addView(UiKit.sectionTitle(c, getString(R.string.bk_section_details)));

        details.addView(UiKit.label(c, getString(optionLabel())));
        TextView optionSelector = UiKit.selector(c, options.get(selectedOption).label);
        optionSelector.setOnClickListener(v -> chooseOption(optionSelector));
        details.addView(optionSelector);

        boolean hotel = MODE_BUSINESS.equals(mode) && "hotel".equals(businessType);
        if (hotel) {
            details.addView(UiKit.label(c, getString(R.string.bk_check_in)));
            TextView checkIn = UiKit.selector(c, bookingDate);
            details.addView(checkIn);
            details.addView(UiKit.label(c, getString(R.string.bk_check_out)));
            TextView checkOut = UiKit.selector(c, checkOutDate);
            details.addView(checkOut);
            checkIn.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.bk_check_in), bookingDate, true, iso -> {
                bookingDate = iso;
                checkIn.setText(iso);
                if (Pickers.nightsBetween(bookingDate, checkOutDate) < 1 || checkOutDate.compareTo(bookingDate) <= 0) {
                    checkOutDate = Pickers.plusDays(iso, 1);
                    checkOut.setText(checkOutDate);
                }
                updateTotal();
            }));
            checkOut.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.bk_check_out), checkOutDate, true, iso -> {
                if (iso.compareTo(bookingDate) <= 0) {
                    ActionMessage.showWarning(this, getString(R.string.bk_error_checkout_after_checkin));
                    return;
                }
                checkOutDate = iso;
                checkOut.setText(iso);
                updateTotal();
            }));
            details.addView(stepper(getString(R.string.bk_rooms), units, 1, 10, v -> {
                units = v;
                updateTotal();
            }));
        } else {
            details.addView(UiKit.label(c, getString(R.string.bk_date)));
            TextView date = UiKit.selector(c, bookingDate);
            date.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.bk_date), bookingDate, true, iso -> {
                bookingDate = iso;
                date.setText(iso);
            }));
            details.addView(date);
            details.addView(UiKit.label(c, getString(R.string.bk_time)));
            TextView time = UiKit.selector(c, bookingTime);
            time.setOnClickListener(v -> Pickers.pickTime(this, getString(R.string.bk_time), bookingTime, hm -> {
                bookingTime = hm;
                time.setText(hm);
            }));
            details.addView(time);
        }

        details.addView(stepper(getString(R.string.bk_guests), guests, 1, 50, v -> {
            guests = v;
            updateTotal();
        }));

        if (MODE_GUIDE.equals(mode) && "multi_day".equals(options.get(selectedOption).value)) {
            details.addView(stepper(getString(R.string.bk_days), days, 1, 30, v -> {
                days = v;
                updateTotal();
            }));
        }
        if (MODE_BUSINESS.equals(mode) && "attraction".equals(businessType)) {
            details.addView(stepper(getString(R.string.bk_tickets), units, 1, 50, v -> {
                units = v;
                updateTotal();
            }));
        }
        if (MODE_BUSINESS.equals(mode) && "transport".equals(businessType)) {
            details.addView(UiKit.label(c, getString(R.string.bk_pickup)));
            etPickup = UiKit.input(c, getString(R.string.bk_pickup_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            details.addView(etPickup);
            details.addView(UiKit.label(c, getString(R.string.bk_dropoff)));
            etDropoff = UiKit.input(c, getString(R.string.bk_dropoff_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            details.addView(etDropoff);
        }
        if (MODE_GUIDE.equals(mode) || MODE_TOUR.equals(mode)
                || (MODE_BUSINESS.equals(mode) && "tour".equals(businessType))) {
            details.addView(UiKit.label(c, getString(R.string.bk_language)));
            TextView lang = UiKit.selector(c, language);
            lang.setOnClickListener(v -> chooseLanguage(lang));
            details.addView(lang);
        }
        content.addView(details);

        LinearLayout contact = UiKit.card(c);
        contact.addView(UiKit.sectionTitle(c, getString(R.string.bk_section_contact)));
        User user = SessionManager.getInstance(c).getUser();
        contact.addView(UiKit.label(c, getString(R.string.common_label_name)));
        etName = UiKit.input(c, getString(R.string.bk_name_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        contact.addView(etName);
        contact.addView(UiKit.label(c, getString(R.string.common_label_phone)));
        etPhone = UiKit.input(c, getString(R.string.bk_phone_hint), InputType.TYPE_CLASS_PHONE);
        contact.addView(etPhone);
        contact.addView(UiKit.label(c, getString(R.string.common_label_email)));
        etEmail = UiKit.input(c, getString(R.string.bk_email_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        contact.addView(etEmail);
        if (user != null) {
            etName.setText(user.getName());
            etPhone.setText(user.getPhone());
            etEmail.setText(user.getEmail());
        }
        contact.addView(UiKit.label(c, getString(R.string.bk_notes)));
        etNotes = UiKit.input(c, getString(R.string.bk_notes_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        contact.addView(etNotes);
        content.addView(contact);

        LinearLayout totals = UiKit.card(c);
        totals.addView(UiKit.sectionTitle(c, getString(R.string.bk_section_total)));
        breakdownView = UiKit.body(c, "");
        totals.addView(breakdownView);
        totalView = UiKit.text(c, "", 24f, R.color.app_dialog_accent, true);
        totalView.setPadding(0, UiKit.dp(c, 6), 0, 0);
        totals.addView(totalView);
        totals.addView(UiKit.caption(c, getString(R.string.bk_total_note)));
        content.addView(totals);

        updateTotal();
    }

    private interface OnValue {
        void onValue(int value);
    }

    /** "Label   [−] n [+]" counter row. */
    private View stepper(String label, int initial, int min, int max, OnValue listener) {
        android.content.Context c = requireContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 14);
        row.setLayoutParams(lp);

        TextView tvLabel = UiKit.text(c, label, 13.5f, R.color.traveller_text_dark, true);
        tvLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tvLabel);

        TextView minus = stepButton("−");
        TextView value = UiKit.text(c, String.valueOf(initial), 16f, R.color.traveller_text_dark, true);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(UiKit.dp(c, 44));
        TextView plus = stepButton("+");
        int[] current = {initial};
        minus.setContentDescription(getString(R.string.bk_cd_decrease, label));
        plus.setContentDescription(getString(R.string.bk_cd_increase, label));
        minus.setOnClickListener(v -> {
            if (current[0] > min) {
                current[0]--;
                value.setText(String.valueOf(current[0]));
                listener.onValue(current[0]);
            }
        });
        plus.setOnClickListener(v -> {
            if (current[0] < max) {
                current[0]++;
                value.setText(String.valueOf(current[0]));
                listener.onValue(current[0]);
            }
        });
        row.addView(minus);
        row.addView(value);
        row.addView(plus);
        return row;
    }

    private TextView stepButton(String symbol) {
        android.content.Context c = requireContext();
        TextView b = UiKit.text(c, symbol, 18f, R.color.app_dialog_accent, true);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(R.drawable.bg_chip_unselected);
        int size = UiKit.dp(c, 40);
        b.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    private void chooseOption(TextView selector) {
        String[] labels = new String[options.size()];
        for (int i = 0; i < options.size(); i++) {
            labels[i] = options.get(i).label;
        }
        ModernDialog.showSingleChoiceSheet(requireContext(), getString(optionLabel()),
                args().getString(ARG_NAME, ""), labels, null, selectedOption, index -> {
                    boolean wasMulti = "multi_day".equals(options.get(selectedOption).value);
                    selectedOption = index;
                    selector.setText(options.get(index).label);
                    boolean isMulti = "multi_day".equals(options.get(index).value);
                    if (wasMulti != isMulti) {
                        render();
                    } else {
                        updateTotal();
                    }
                });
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
                String pickup = etPickup.getText().toString().trim();
                String dropoff = etDropoff.getText().toString().trim();
                body.addProperty("pickup_location", pickup.isEmpty() ? "Hotel Lobby" : pickup);
                body.addProperty("dropoff_location", dropoff.isEmpty() ? "Angkor Archaeological Park" : dropoff);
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
