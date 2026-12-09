package com.example.smarttourismapp.ui.traveller.map;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.FavoriteToggleData;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.discover.BusinessDetailFragment;
import com.example.smarttourismapp.ui.traveller.discover.DiscoverListFragment;
import com.example.smarttourismapp.ui.traveller.discover.PlaceLinks;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.JsonObject;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Smart Map tab: attractions ({@code travel/places}) and businesses ({@code travel/businesses})
 * on OpenStreetMap, the traveller's position (with permission), and for a selected spot the
 * distance plus estimated time on foot, by bicycle, motorbike and car, with a directions link.
 */
public class SmartMapFragment extends Fragment {

    static final String FILTER_ALL = "all";
    static final String FILTER_PLACES = "places";
    static final String FILTER_HOTELS = "hotels";
    static final String FILTER_RESTAURANTS = "restaurants";
    static final String FILTER_TRANSPORT = "transport";
    static final String FILTER_OTHER = "other";

    private static final GeoPoint CAMBODIA = new GeoPoint(12.5657, 104.9910);
    /** Cambodia's extent (north, east, south, west). */
    private static final double KH_NORTH = 14.70, KH_EAST = 107.65, KH_SOUTH = 10.40, KH_WEST = 102.30;

    /**
     * Frames the whole country in the part of the map the bottom panel leaves visible. osmdroid has
     * no map padding, so the box is stretched south by the share of the map the panel covers.
     */
    private void fitCambodia(int mapHeight, int panelHeight) {
        if (map == null || mapHeight <= 0) {
            return;
        }
        double covered = Math.max(0, Math.min(0.6, panelHeight / (double) mapHeight));
        double south = KH_SOUTH - (KH_NORTH - KH_SOUTH) * covered / (1 - covered);
        map.zoomToBoundingBox(new BoundingBox(KH_NORTH, KH_EAST, south, KH_WEST), false, UiKit.dp(requireContext(), 16));
        // osmdroid only rebuilds its projection on layout; without this the first frame keeps the
        // old camera until something else (like the panel resizing) triggers a layout pass.
        map.requestLayout();
        map.invalidate();
    }
    /**
     * OpenStreetMap's standard tiles, used under its tile usage policy
     * (https://operations.osmfoundation.org/policies/tiles/): the app identifies itself with
     * {@link #userAgent}, shows the attribution, and osmdroid caches tiles on the device.
     * The source name differs from osmdroid's built-in "Mapnik" so tiles cached while requests
     * were being refused ("Access blocked" images) are never shown again.
     */
    private static final String MAP_ATTRIBUTION = "© OpenStreetMap contributors";
    private static final ITileSource TILES = new XYTileSource("OpenStreetMapStandard", 0, 19, 256, ".png",
            new String[]{"https://tile.openstreetmap.org/"}, MAP_ATTRIBUTION);
    private static final int NEARBY_SHOWN = 6;

    /** One mappable spot: a place or a business. */
    static final class Spot {
        final long id;
        final boolean isPlace;
        final String kind;
        final String name;
        final String subtitle;
        final double rating;
        final double lat;
        final double lng;
        final JsonObject source;

        Spot(long id, boolean isPlace, String kind, String name, String subtitle, double rating,
             double lat, double lng, JsonObject source) {
            this.id = id;
            this.isPlace = isPlace;
            this.kind = kind;
            this.name = name;
            this.subtitle = subtitle;
            this.rating = rating;
            this.lat = lat;
            this.lng = lng;
            this.source = source;
        }
    }

    private MapView map;
    @Nullable
    private MyLocationNewOverlay locationOverlay;
    private LinearLayout panel;
    private ProgressBar progress;
    private final List<TextView> filterChips = new ArrayList<>();
    private final List<Spot> spots = new ArrayList<>();
    private final Map<Spot, Marker> markers = new HashMap<>();
    private String filter = FILTER_ALL;
    @Nullable
    private Spot selected;
    private TravelEstimates.Mode mode = TravelEstimates.Mode.WALK;
    private int pendingLoads;
    private boolean centeredOnUser;
    @Nullable
    private GeoPoint lastPanelLocation;
    private boolean lastPanelInArea;

    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasLocationPermission()) {
                    startLocation();
                } else if (isAdded()) {
                    ActionMessage.showInfo(this, getString(R.string.ix_map_location_denied));
                }
                renderPanel();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context c = requireContext();
        Configuration.getInstance().load(c, c.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(userAgent(c));

        // Same header as the other tabs (title, subtitle, chips on the screen background); the map
        // sits below it so its center is the visible center.
        LinearLayout screen = new LinearLayout(c);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundColor(ContextCompat.getColor(c, R.color.traveller_screen_bg));
        screen.addView(buildHeader(inflater, screen));
        FrameLayout root = new FrameLayout(c);
        screen.addView(root, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        map = new MapView(c);
        map.setTileSource(TILES);
        map.setMultiTouchControls(true);
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        map.setTilesScaledToDpi(true);
        map.getController().setZoom(7.0);
        map.getController().setCenter(CAMBODIA);
        map.setContentDescription(getString(R.string.ix_map_title));
        root.addView(map, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));


        progress = new ProgressBar(c);
        progress.setIndeterminateTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        root.addView(progress, new FrameLayout.LayoutParams(UiKit.dp(c, 40), UiKit.dp(c, 40), Gravity.CENTER));

        ScrollView panelScroll = new ScrollView(c);
        panelScroll.setVerticalScrollBarEnabled(false);
        panelScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        // Pad the scroller (instead of margining it) so the card's shadow is drawn inside its
        // bounds rather than clipped into a grey strip above the bottom bar.
        int m = UiKit.dp(c, 12);
        panelScroll.setPadding(m, m, m, m);
        panelScroll.setClipToPadding(false);
        panel = UiKit.card(c);
        panel.setElevation(UiKit.dp(c, 4));
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        panelScroll.addView(panel, cardLp);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        root.addView(panelScroll, plp);
        panelScroll.post(() -> {
            // Keep the panel from covering more than ~45% of the map.
            int max = (int) (root.getHeight() * 0.45f);
            if (panelScroll.getHeight() > max && max > 0) {
                ViewGroup.LayoutParams lp = panelScroll.getLayoutParams();
                lp.height = max;
                panelScroll.setLayoutParams(lp);
            }
            fitCambodia(root.getHeight(), Math.min(panelScroll.getHeight(), max > 0 ? max : panelScroll.getHeight()));
        });

        FloatingActionButton locate = new FloatingActionButton(c);
        locate.setImageResource(R.drawable.ic_my_location);
        locate.setContentDescription(getString(R.string.ix_map_my_location));
        locate.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
        locate.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        locate.setCompatElevation(UiKit.dp(c, 3));
        locate.setOnClickListener(v -> onLocateClicked());
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.TOP);
        // Top corner of the map, clear of the bottom panel however tall it grows.
        flp.setMarginEnd(UiKit.dp(c, 16));
        flp.topMargin = UiKit.dp(c, 16);
        root.addView(locate, flp);
        return screen;
    }

    private View buildHeader(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent) {
        Context c = parent.getContext();
        LinearLayout header = new LinearLayout(c);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(ContextCompat.getColor(c, R.color.traveller_screen_bg));

        View top = inflater.inflate(R.layout.layout_parity_header, header, false);
        top.findViewById(R.id.btnBack).setVisibility(View.GONE); // tab root, nothing to go back to
        ((TextView) top.findViewById(R.id.tvHeaderTitle)).setText(R.string.ix_map_title);
        TextView subtitle = top.findViewById(R.id.tvHeaderSubtitle);
        subtitle.setText(R.string.ix_map_subtitle);
        subtitle.setVisibility(View.VISIBLE);
        header.addView(top);

        // Chip row as on the other tabs: starts on the 20dp content edge, scrolls edge to edge.
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout chips = new LinearLayout(c);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(UiKit.dp(c, 20), UiKit.dp(c, 12), UiKit.dp(c, 20), UiKit.dp(c, 12));
        scroll.addView(chips);
        addFilter(c, chips, FILTER_ALL, R.string.parity_filter_all);
        addFilter(c, chips, FILTER_PLACES, R.string.ix_map_attractions);
        addFilter(c, chips, FILTER_HOTELS, R.string.ix_map_hotels);
        addFilter(c, chips, FILTER_RESTAURANTS, R.string.ix_map_restaurants);
        addFilter(c, chips, FILTER_TRANSPORT, R.string.ix_map_transport);
        header.addView(scroll);
        return header;
    }

    private void addFilter(Context c, LinearLayout row, String key, int label) {
        TextView chip = UiKit.chip(c, getString(label), key.equals(filter));
        if (!FILTER_ALL.equals(key)) {
            // The dot matches the pins of this kind, so the chip row is also the map legend.
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(kindColor(c, key));
            dot.setStroke(UiKit.dp(c, 1.5f), Color.WHITE);
            int size = UiKit.dp(c, 10);
            dot.setBounds(0, 0, size, size);
            chip.setCompoundDrawablesRelative(dot, null, null, null);
            chip.setCompoundDrawablePadding(UiKit.dp(c, 6));
        }
        chip.setOnClickListener(v -> {
            filter = key;
            for (TextView t : filterChips) {
                UiKit.setChipSelected(t, t == chip);
            }
            if (selected != null && !matches(selected, filter)) {
                selected = null;
            }
            refreshMarkers();
            renderPanel();
        });
        filterChips.add(chip);
        row.addView(chip);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (hasLocationPermission()) {
            startLocation();
        }
        loadSpots();
        renderPanel();
    }

    // ------------------------------------------------------------------ data

    private void loadSpots() {
        spots.clear();
        pendingLoads = 2;
        progress.setVisibility(View.VISIBLE);
        Map<String, String> pq = new HashMap<>();
        pq.put("per_page", "100");
        pq.put("sort_by", "popular");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPlacesJson(pq), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                for (JsonObject p : Json.list(JsonCall.data(body), "places", "data")) {
                    double lat = Json.num(p, "latitude");
                    double lng = Json.num(p, "longitude");
                    if (!validCoordinate(lat, lng)) {
                        continue;
                    }
                    spots.add(new Spot(Json.id(p), true, FILTER_PLACES, Json.str(p, "name"),
                            DiscoverListFragment.join(Json.str(p, "category_name"), Json.str(p, "province_name")),
                            Json.num(p, "rating"), lat, lng, p));
                }
                loaded(null);
            }

            @Override
            public void onError(@NonNull String message) {
                loaded(message);
            }
        });
        Map<String, String> bq = new HashMap<>();
        bq.put("per_page", "50");
        bq.put("sort", "rating");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getBusinesses(bq), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                for (JsonObject b : Json.list(JsonCall.data(body), "businesses", "data")) {
                    double lat = Json.num(b, "latitude");
                    double lng = Json.num(b, "longitude");
                    if (!validCoordinate(lat, lng)) {
                        continue;
                    }
                    String category = Json.str(b, "category");
                    spots.add(new Spot(Json.id(b), false, businessKind(category), Json.str(b, "name"),
                            DiscoverListFragment.join(category, Json.str(b, "province")),
                            Json.num(b, "rating"), lat, lng, b));
                }
                loaded(null);
            }

            @Override
            public void onError(@NonNull String message) {
                loaded(message);
            }
        });
    }

    private void loaded(@Nullable String error) {
        pendingLoads--;
        if (error != null && isAdded()) {
            ActionMessage.showError(this, error);
        }
        if (pendingLoads > 0 || !isAdded()) {
            return;
        }
        progress.setVisibility(View.GONE);
        refreshMarkers();
        renderPanel();
    }

    @VisibleForTesting
    static boolean validCoordinate(double lat, double lng) {
        return !(lat == 0 && lng == 0) && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180;
    }

    /** Maps a business category name to a map filter. */
    @VisibleForTesting
    @NonNull
    static String businessKind(@Nullable String category) {
        String c = category == null ? "" : category.toLowerCase(Locale.US);
        if (c.matches(".*(hotel|resort|guest ?house|hostel|villa|lodge|homestay|accommodation).*")) {
            return FILTER_HOTELS;
        }
        if (c.matches(".*(restaurant|cafe|café|coffee|food|bar|bakery|dining|eatery).*")) {
            return FILTER_RESTAURANTS;
        }
        if (c.matches(".*(transport|bus|taxi|tuk|car rental|rental|boat|ferry|van|travel agency|airline).*")) {
            return FILTER_TRANSPORT;
        }
        return FILTER_OTHER;
    }

    static boolean matches(@NonNull Spot s, @NonNull String filter) {
        return FILTER_ALL.equals(filter) || filter.equals(s.kind);
    }

    // ------------------------------------------------------------------ markers

    private void refreshMarkers() {
        if (map == null) {
            return;
        }
        for (Marker m : markers.values()) {
            map.getOverlays().remove(m);
        }
        markers.clear();
        for (Spot s : spots) {
            if (!matches(s, filter)) {
                continue;
            }
            Marker m = new Marker(map);
            m.setPosition(new GeoPoint(s.lat, s.lng));
            m.setTitle(s.name);
            styleMarker(m, s, s == selected);
            m.setInfoWindow(null);
            m.setOnMarkerClickListener((marker, mapView) -> {
                select(s, false);
                return true;
            });
            markers.put(s, m);
            map.getOverlays().add(m);
        }
        bringSelectedToFront();
        map.invalidate();
    }

    private void styleMarker(@NonNull Marker m, @NonNull Spot s, boolean isSelected) {
        if (isSelected) {
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            m.setIcon(selectedPin(s.kind));
        } else {
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            m.setIcon(dot(s.kind));
        }
    }

    private void bringSelectedToFront() {
        Marker m = selected == null ? null : markers.get(selected);
        if (m != null) {
            map.getOverlays().remove(m);
            map.getOverlays().add(m);
        }
    }

    /** Pin colour per kind; the filter chips show the same colours as a legend. */
    static int kindColor(@NonNull Context c, @NonNull String kind) {
        switch (kind) {
            case FILTER_HOTELS: return 0xFFD97706;
            case FILTER_RESTAURANTS: return 0xFFDC2626;
            case FILTER_TRANSPORT: return 0xFF0D9488;
            case FILTER_OTHER: return 0xFF64748B;
            default: return ContextCompat.getColor(c, R.color.traveller_navy);
        }
    }

    /** Small dot with a white ring: readable even where many spots overlap. */
    private Drawable dot(String kind) {
        Context c = requireContext();
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(kindColor(c, kind));
        d.setStroke(UiKit.dp(c, 2.5f), Color.WHITE);
        int size = UiKit.dp(c, 18);
        d.setSize(size, size);
        d.setBounds(0, 0, size, size);
        return d;
    }

    private Drawable selectedPin(String kind) {
        Drawable d = ContextCompat.getDrawable(requireContext(), R.drawable.ic_location_pin);
        if (d == null) {
            return dot(kind);
        }
        d = DrawableCompat.wrap(d.mutate());
        DrawableCompat.setTint(d, kindColor(requireContext(), kind));
        // osmdroid sizes markers by the icon's intrinsic size, so draw the vector at 44dp.
        int size = UiKit.dp(requireContext(), 44);
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        d.setBounds(0, 0, size, size);
        d.draw(canvas);
        return new android.graphics.drawable.BitmapDrawable(getResources(), bitmap);
    }

    private void select(@Nullable Spot s, boolean moveCamera) {
        Spot previous = selected;
        selected = s;
        if (map != null) {
            Marker old = previous == null ? null : markers.get(previous);
            if (old != null) {
                styleMarker(old, previous, false);
            }
            Marker now = s == null ? null : markers.get(s);
            if (now != null) {
                styleMarker(now, s, true);
                bringSelectedToFront();
            }
            map.invalidate();
        }
        if (s != null && moveCamera) {
            map.getController().animateTo(new GeoPoint(s.lat, s.lng));
        }
        renderPanel();
    }

    // ------------------------------------------------------------------ location

    private boolean hasLocationPermission() {
        Context c = getContext();
        return c != null && (ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }

    private void requestLocation() {
        locationPermission.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    private void startLocation() {
        if (map == null || locationOverlay != null) {
            return;
        }
        GpsMyLocationProvider provider = new GpsMyLocationProvider(requireContext());
        provider.addLocationSource(android.location.LocationManager.NETWORK_PROVIDER);
        MapView mapView = map;
        locationOverlay = new MyLocationNewOverlay(provider, map) {
            @Override
            public void onLocationChanged(android.location.Location location,
                                          org.osmdroid.views.overlay.mylocation.IMyLocationProvider source) {
                super.onLocationChanged(location, source);
                // Called on a provider thread; the panel follows the user as they move.
                mapView.post(SmartMapFragment.this::onLocationUpdate);
            }
        };
        locationOverlay.enableMyLocation();
        map.getOverlays().add(locationOverlay);
    }

    /** Centers on the user once they are in Cambodia and refreshes distances after real moves. */
    private void onLocationUpdate() {
        if (!isAdded() || map == null || locationOverlay == null) {
            return;
        }
        GeoPoint me = locationOverlay.getMyLocation();
        if (me == null) {
            return;
        }
        boolean inArea = inServiceArea(me.getLatitude(), me.getLongitude());
        if (inArea && !centeredOnUser) {
            centeredOnUser = true;
            map.getController().setZoom(13.0);
            map.getController().animateTo(me);
        }
        if (shouldRefreshPanel(lastPanelLocation, lastPanelInArea, me, inArea)) {
            lastPanelLocation = new GeoPoint(me.getLatitude(), me.getLongitude());
            lastPanelInArea = inArea;
            renderPanel();
        }
    }

    /** First fix, entering or leaving Cambodia, or moving more than 100 m. */
    @VisibleForTesting
    static boolean shouldRefreshPanel(@Nullable GeoPoint last, boolean lastInArea, @NonNull GeoPoint now, boolean inArea) {
        if (last == null || lastInArea != inArea) {
            return true;
        }
        return TravelEstimates.straightLineKm(last.getLatitude(), last.getLongitude(),
                now.getLatitude(), now.getLongitude()) > 0.1;
    }

    @Nullable
    private GeoPoint myLocation() {
        return locationOverlay != null ? locationOverlay.getMyLocation() : null;
    }

    /**
     * "SmartTourismApp/1.0 (Android)". OpenStreetMap refuses tiles to generic or template user
     * agents such as osmdroid's default or a com.example package name, answering with
     * "Access blocked" images, so the app names itself.
     */
    @NonNull
    static String userAgent(@NonNull Context c) {
        String version = "1.0";
        try {
            String v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            if (v != null && !v.trim().isEmpty()) {
                version = v.trim();
            }
        } catch (Exception ignored) {
            // keep the default version
        }
        return "SmartTourismApp/" + version + " (Android)";
    }

    /** The user's location when it is in Cambodia; distances from anywhere else mean nothing here. */
    @Nullable
    private GeoPoint usableLocation() {
        GeoPoint me = myLocation();
        return me != null && inServiceArea(me.getLatitude(), me.getLongitude()) ? me : null;
    }

    /** Cambodia's bounding box with about 50 km of margin for border towns. */
    @VisibleForTesting
    static boolean inServiceArea(double lat, double lng) {
        return lat >= 9.4 && lat <= 15.1 && lng >= 101.8 && lng <= 108.1;
    }

    private void onLocateClicked() {
        if (!hasLocationPermission()) {
            requestLocation();
            return;
        }
        startLocation();
        GeoPoint me = myLocation();
        if (me != null && !inServiceArea(me.getLatitude(), me.getLongitude())) {
            ActionMessage.showInfo(this, getString(R.string.ix_map_outside_area));
        } else if (me != null) {
            map.getController().setZoom(14.0);
            map.getController().animateTo(me);
        } else {
            ActionMessage.showInfo(this, getString(R.string.ix_map_locating));
        }
    }

    // ------------------------------------------------------------------ panel

    private void renderPanel() {
        if (panel == null || !isAdded()) {
            return;
        }
        renderPanelBody();
        TextView credit = UiKit.caption(requireContext(), MAP_ATTRIBUTION);
        credit.setTextSize(10f);
        credit.setPadding(0, UiKit.dp(requireContext(), 6), 0, 0);
        panel.addView(credit);
    }

    private void renderPanelBody() {
        Context c = requireContext();
        panel.removeAllViews();
        GeoPoint me = usableLocation();
        if (selected != null) {
            renderSelected(c, selected, me);
            return;
        }
        if (me == null) {
            panel.addView(panelTitle(c));
            int hint = !hasLocationPermission() ? R.string.ix_map_location_hint
                    : myLocation() != null ? R.string.ix_map_outside_area : R.string.ix_map_locating;
            panel.addView(UiKit.body(c, getString(hint)));
            if (!hasLocationPermission()) {
                MaterialButton allow = UiKit.button(c, getString(R.string.ix_map_allow_location), true);
                allow.setOnClickListener(v -> requestLocation());
                panel.addView(allow);
            }
            return;
        }
        List<Spot> nearby = nearest(me.getLatitude(), me.getLongitude(), filter, NEARBY_SHOWN);
        panel.addView(panelTitle(c));
        if (nearby.isEmpty()) {
            panel.addView(UiKit.body(c, getString(R.string.ix_map_nothing_here)));
        }
        for (Spot s : nearby) {
            double km = TravelEstimates.straightLineKm(me.getLatitude(), me.getLongitude(), s.lat, s.lng);
            LinearLayout row = UiKit.infoRow(c, s.name, TravelEstimates.formatDistance(TravelEstimates.roadKm(km)));
            row.setContentDescription(s.name);
            row.setOnClickListener(v -> select(s, true));
            panel.addView(row);
        }
    }

    /** "Near you" with the number of spots on the map at the right. */
    private View panelTitle(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiKit.text(c, getString(R.string.ix_map_nearby), 16f, R.color.traveller_text_dark, true);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView count = UiKit.text(c, getString(R.string.ix_map_count, countVisible()), 12f, R.color.traveller_text_muted, false);
        row.addView(count);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiKit.dp(c, 6);
        row.setLayoutParams(lp);
        return row;
    }

    private int countVisible() {
        int n = 0;
        for (Spot s : spots) {
            if (matches(s, filter)) {
                n++;
            }
        }
        return n;
    }

    @NonNull
    private List<Spot> nearest(double lat, double lng, String filter, int limit) {
        List<Spot> candidates = new ArrayList<>();
        for (Spot s : spots) {
            if (matches(s, filter)) {
                candidates.add(s);
            }
        }
        candidates.sort((a, b) -> Double.compare(
                TravelEstimates.straightLineKm(lat, lng, a.lat, a.lng),
                TravelEstimates.straightLineKm(lat, lng, b.lat, b.lng)));
        return candidates.size() > limit ? candidates.subList(0, limit) : candidates;
    }

    private void renderSelected(Context c, Spot s, @Nullable GeoPoint me) {
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = UiKit.text(c, s.name, 16f, R.color.traveller_text_dark, true);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(name);
        android.widget.ImageView close = new android.widget.ImageView(c);
        close.setImageResource(R.drawable.ic_msg_close);
        close.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_muted)));
        close.setBackgroundResource(R.drawable.bg_header_btn);
        int pad = UiKit.dp(c, 8);
        close.setPadding(pad, pad, pad, pad);
        close.setContentDescription(getString(R.string.common_cancel));
        close.setOnClickListener(v -> select(null, false));
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(UiKit.dp(c, 32), UiKit.dp(c, 32));
        closeLp.setMarginStart(UiKit.dp(c, 12));
        top.addView(close, closeLp);
        panel.addView(top);
        panel.addView(UiKit.caption(c, DiscoverListFragment.join(s.subtitle,
                s.rating > 0 ? String.format(Locale.US, "★ %.1f", s.rating) : "")));

        if (me != null) {
            double km = TravelEstimates.straightLineKm(me.getLatitude(), me.getLongitude(), s.lat, s.lng);
            panel.addView(UiKit.infoRow(c, getString(R.string.ix_map_distance),
                    TravelEstimates.formatDistance(TravelEstimates.roadKm(km))));
            HorizontalScrollView scroll = new HorizontalScrollView(c);
            scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout modes = new LinearLayout(c);
            modes.setOrientation(LinearLayout.HORIZONTAL);
            modes.setPadding(0, UiKit.dp(c, 8), 0, 0);
            scroll.addView(modes);
            List<TextView> chips = new ArrayList<>();
            for (TravelEstimates.Mode m : TravelEstimates.Mode.values()) {
                String label = modeLabel(m) + " · " + TravelEstimates.formatDuration(
                        TravelEstimates.minutes(km, m), getString(R.string.ix_unit_min), getString(R.string.ix_unit_hour));
                TextView chip = UiKit.chip(c, label, m == mode);
                chip.setOnClickListener(v -> {
                    mode = m;
                    for (TextView t : chips) {
                        UiKit.setChipSelected(t, t == chip);
                    }
                });
                chips.add(chip);
                modes.addView(chip);
            }
            panel.addView(scroll);
            panel.addView(UiKit.caption(c, getString(R.string.ix_map_estimate_note)));
        } else {
            panel.addView(UiKit.caption(c, getString(R.string.ix_map_location_hint)));
        }

        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton details = UiKit.button(c, getString(R.string.ix_map_details), false);
        details.setOnClickListener(v -> openDetails(s));
        actions.addView(details, weight(c));
        if (s.isPlace) {
            MaterialButton save = UiKit.button(c, getString(R.string.ix_map_save), false);
            save.setOnClickListener(v -> toggleSaved(s, save));
            actions.addView(save, weight(c));
        }
        MaterialButton go = UiKit.button(c, getString(R.string.ix_map_directions), true);
        go.setOnClickListener(v -> openDirections(s));
        actions.addView(go, weight(c));
        panel.addView(actions);
    }

    private LinearLayout.LayoutParams weight(Context c) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(UiKit.dp(c, 6));
        return lp;
    }

    private String modeLabel(TravelEstimates.Mode m) {
        switch (m) {
            case WALK: return getString(R.string.ix_mode_walk);
            case BICYCLE: return getString(R.string.ix_mode_bicycle);
            case MOTORCYCLE: return getString(R.string.ix_mode_motorcycle);
            default: return getString(R.string.ix_mode_car);
        }
    }

    private void openDetails(Spot s) {
        if (s.isPlace) {
            PlaceLinks.open(this, s.source);
        } else {
            TravellerNav.push(this, BusinessDetailFragment.newInstance(s.id));
        }
    }

    /** Opens turn-by-turn directions in a maps app (or the browser) for the chosen way of travel. */
    private void openDirections(Spot s) {
        String url = "https://www.google.com/maps/dir/?api=1&destination=" + s.lat + "," + s.lng
                + "&travelmode=" + TravelEstimates.mapsTravelMode(mode);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    /**
     * {@code POST travel/favorites/toggle/{placeId}}: the map does not know whether a place is
     * already saved, so it lets the server flip it and reports the resulting state.
     */
    private void toggleSaved(Spot s, MaterialButton button) {
        if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
            ActionMessage.showWarning(this, getString(R.string.parity_error_login_required));
            return;
        }
        button.setEnabled(false);
        ApiClient.getApiService().toggleFavorite(s.id).enqueue(new Callback<ApiResponse<FavoriteToggleData>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<FavoriteToggleData>> call,
                                   @NonNull Response<ApiResponse<FavoriteToggleData>> response) {
                if (!isAdded()) {
                    return;
                }
                button.setEnabled(true);
                ApiResponse<FavoriteToggleData> body = response.body();
                if (!response.isSuccessful() || body == null || body.getData() == null) {
                    ActionMessage.showError(SmartMapFragment.this,
                            ApiClient.parseErrorMessage(response, getString(R.string.parity_error_generic)));
                    return;
                }
                boolean fav = body.getData().isFavorite();
                SavedRepository.getInstance().setSavedByDestinationId(String.valueOf(s.id), fav);
                SavedRepository.getInstance().fetchFavorites(requireContext(), null);
                ActionMessage.showSuccess(SmartMapFragment.this,
                        getString(fav ? R.string.ix_map_saved : R.string.ix_map_unsaved, s.name));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<FavoriteToggleData>> call, @NonNull Throwable t) {
                if (isAdded()) {
                    button.setEnabled(true);
                    ActionMessage.showError(SmartMapFragment.this, getString(R.string.parity_error_network));
                }
            }
        });
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) {
            map.onResume();
        }
        if (locationOverlay != null) {
            locationOverlay.enableMyLocation();
        } else if (hasLocationPermission()) {
            startLocation();
        }
    }

    @Override
    public void onPause() {
        if (locationOverlay != null) {
            locationOverlay.disableMyLocation();
        }
        if (map != null) {
            map.onPause();
        }
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        if (locationOverlay != null) {
            locationOverlay.disableMyLocation();
            locationOverlay = null;
        }
        lastPanelLocation = null;
        centeredOnUser = false;
        markers.clear();
        filterChips.clear();
        if (map != null) {
            map.onDetach();
            map = null;
        }
        panel = null;
        super.onDestroyView();
    }
}
