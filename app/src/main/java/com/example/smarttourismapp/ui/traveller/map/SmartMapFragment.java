package com.example.smarttourismapp.ui.traveller.map;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.VisibleForTesting;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.widget.NestedScrollView;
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
import com.example.smarttourismapp.ui.traveller.discover.PlaceLinks;
import com.example.smarttourismapp.ui.traveller.map.SmartMapData.MapPlace;
import com.example.smarttourismapp.ui.traveller.map.SmartMapData.Ranked;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.JsonObject;

import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.IMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;

/**
 * Smart Map tab, with the website's Smart Map features: live GPS tracking (or a city or a
 * point picked on the map as the start), catalog places, partner businesses and nearby
 * OpenStreetMap spots, search, category and distance filters, AI picks, road routes for
 * walking, bicycle, motorbike and car with alternatives, a custom speed and arrival time,
 * and recent places. The list and details live in a bottom sheet over the map.
 *
 * <p>The tab is replaced, not hidden, when the traveller switches tabs, but the fragment
 * instance is kept: everything except views is kept in fields so the map comes back as it was.
 */
public class SmartMapFragment extends Fragment {

    private static final int SRC_PRESET = 0;
    private static final int SRC_GPS = 1;
    private static final int SRC_MANUAL = 2;

    private static final int GPS_IDLE = 0;
    private static final int GPS_DETECTING = 1;
    private static final int GPS_READY = 2;
    private static final int GPS_SLOW = 3;
    private static final int GPS_DENIED = 4;
    private static final int GPS_OFF = 5;

    /** Cambodia's extent (north, east, south, west). */
    private static final double KH_NORTH = 14.70, KH_EAST = 107.65, KH_SOUTH = 10.40, KH_WEST = 102.30;

    /**
     * OpenStreetMap's standard tiles, used under its tile usage policy: the app identifies itself
     * with {@link #userAgent}, shows the attribution, and osmdroid caches tiles on the device.
     */
    private static final String MAP_ATTRIBUTION = "© OpenStreetMap contributors";
    private static final ITileSource TILES = new XYTileSource("OpenStreetMapStandard", 0, 19, 256, ".png",
            new String[]{"https://tile.openstreetmap.org/"}, MAP_ATTRIBUTION);

    private static final int MARKER_LIMIT = 200;
    private static final int NEARBY_PAGE = 40;
    private static final int OSM_RADIUS_M = 5000;
    private static final long GPS_SLOW_MS = 12_000;
    /** Distances and the list refresh after the start point moves this far. */
    private static final double REFRESH_MOVE_KM = 0.03;
    /** While navigating with live GPS, the route is fetched again after moving this far... */
    private static final double REROUTE_MOVE_KM = 0.15;
    /** ...but not more often than this. */
    private static final long REROUTE_MIN_MS = 15_000;

    private static final int GREEN = 0xFF059669;
    private static final int AMBER_TEXT = 0xFFB45309;
    private static final int AMBER_BG = 0x26F59E0B;
    private static final int ROSE_TEXT = 0xFFE11D48;
    private static final int ROSE_BG = 0x22E11D48;
    private static final int BLUE = 0xFF2563EB;
    private static final int BLUE_BG = 0x1A2563EB;
    private static final int ROUTE_ALT = 0xFF94A3B8;

    private static final ExecutorService IO = Executors.newFixedThreadPool(2);
    private static final Map<String, List<MapPlace>> OSM_CACHE = new ConcurrentHashMap<>();
    private static volatile OkHttpClient http;
    /** The permission prompt opens by itself once per app run, as the website asks on open. */
    private static boolean askedPermissionThisRun;

    /** An AI pick: a shortcut that filters, picks a spot and explains why. */
    static final class AiPick {
        final String key;
        @StringRes
        final int label;
        @Nullable
        final String category;

        AiPick(String key, int label, @Nullable String category) {
            this.key = key;
            this.label = label;
            this.category = category;
        }
    }

    private static final List<AiPick> AI_POOL = Collections.unmodifiableList(Arrays.asList(
            new AiPick("nearest_cafe", R.string.sm_ai_nearest_cafe, SmartMapData.CAT_CAFE),
            new AiPick("nearby_restaurants", R.string.sm_ai_restaurants, SmartMapData.CAT_RESTAURANT),
            new AiPick("nearby_hotels", R.string.sm_ai_hotels, SmartMapData.CAT_HOTEL),
            new AiPick("attractions_5km", R.string.sm_ai_attractions5, SmartMapData.CAT_ATTRACTION_OR_TEMPLE),
            new AiPick("nearest_temple", R.string.sm_ai_temples, SmartMapData.CAT_TEMPLE),
            new AiPick("parks_nature", R.string.sm_ai_parks, SmartMapData.CAT_PARK),
            new AiPick("random_discovery", R.string.sm_ai_surprise, null),
            new AiPick("fastest_route", R.string.sm_ai_fastest, null)));

    private final Random random = new Random();
    private final Handler main = new Handler(Looper.getMainLooper());

    // ------------------------------------------------------------------ state (kept across tab switches)

    private final List<MapPlace> catalog = new ArrayList<>();
    private final List<MapPlace> osm = new ArrayList<>();
    private List<Ranked> ranked = new ArrayList<>();
    private List<Ranked> filtered = new ArrayList<>();
    private boolean catalogLoaded;
    private boolean catalogLoading;
    @Nullable
    private String catalogError;
    private int pendingLoads;
    private int catalogToken;
    private boolean osmLoading;
    @Nullable
    private String osmKey;
    private int osmToken;

    private double originLat = SmartMapData.PRESETS.get(0).lat;
    private double originLng = SmartMapData.PRESETS.get(0).lng;
    private int source = SRC_PRESET;
    private int gpsStatus = GPS_IDLE;
    private int dismissedGpsNotice = -1;
    /** Whether a GPS fix should become the start point (false after picking a city or a point). */
    private boolean autoGps = true;
    private boolean permissionPending;
    private long permissionAskedAt;
    private boolean userAskedPermission;
    @Nullable
    private GeoPoint lastFix;
    private double rankedLat = Double.NaN;
    private double rankedLng = Double.NaN;

    private String category = SmartMapData.CAT_ALL;
    private int radiusKm;
    private String query = "";
    @Nullable
    private MapPlace selected;
    private List<AiPick> aiPicks;
    @Nullable
    private String activeAiKey;
    @Nullable
    private String[] insight;
    /** AI picks rank by rating only among places this close (km). */
    private static final double AI_PICK_RADIUS_KM = 10;
    private boolean spotlightDone;

    @Nullable
    private MapPlace navTarget;
    private SmartRouting.Mode mode = SmartRouting.Mode.CAR;
    private int customSpeed;
    @Nullable
    private SmartRouting.Result routeResult;
    @Nullable
    private String selectedRouteId;
    private boolean routing;
    private boolean fitRoutePending;
    private int routeToken;
    private double routeOriginLat;
    private double routeOriginLng;
    private long routeAt;

    private boolean pickingOrigin;
    private int nearbyShown = NEARBY_PAGE;
    private List<RecentPlacesStore.Entry> recent = new ArrayList<>();
    @Nullable
    private RecentPlacesStore store;
    @Nullable
    private GeoPoint savedCenter;
    private double savedZoom;

    // ------------------------------------------------------------------ views

    @Nullable
    private MapView map;
    @Nullable
    private TrackingOverlay locationOverlay;
    @Nullable
    private MapEventsOverlay eventsOverlay;
    @Nullable
    private Marker originMarker;
    private final List<Polyline> routeLines = new ArrayList<>();
    private final Map<String, Marker> markers = new HashMap<>();
    private String markerSignature = "";
    private final Map<String, Drawable> iconCache = new HashMap<>();
    private final List<TextView> categoryChips = new ArrayList<>();
    @Nullable
    private EditText searchInput;
    @Nullable
    private CoordinatorLayout body;
    @Nullable
    private NestedScrollView sheet;
    @Nullable
    private BottomSheetBehavior<NestedScrollView> sheetBehavior;
    @Nullable
    private TextView statusPill;
    @Nullable
    private TextView pickBanner;
    @Nullable
    private FloatingActionButton locateFab;
    @Nullable
    private FloatingActionButton pickFab;
    @Nullable
    private FloatingActionButton fitFab;
    @Nullable
    private ProgressBar progress;
    @Nullable
    private LinearLayout controlsSection, noticeSection, navSection, insightSection, selectedSection, aiSection,
            nearbySection, recentSection;

    private final Runnable searchRunnable = this::applyFilters;
    private final Runnable gpsSlowRunnable = () -> {
        if (gpsStatus == GPS_DETECTING) {
            gpsStatus = GPS_SLOW;
            renderAll();
            trySpotlight();
        }
    };
    private final Runnable restoreTick = new Runnable() {
        @Override
        public void run() {
            renderRecent();
            if (store != null && store.restoreMillisLeft(System.currentTimeMillis()) > 0 && recentSection != null) {
                main.postDelayed(this, 1000);
            }
        }
    };

    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                permissionPending = false;
                boolean dialogShown = SystemClock.elapsedRealtime() - permissionAskedAt > 400;
                if (hasLocationPermission()) {
                    gpsStatus = GPS_IDLE;
                    beginLocation();
                } else {
                    gpsStatus = GPS_DENIED;
                    // "Don't ask again": the system answers at once, so the settings page is the only way.
                    if (userAskedPermission && !dialogShown) {
                        openAppSettings();
                    }
                }
                userAskedPermission = false;
                renderAll();
                trySpotlight();
            });

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new RecentPlacesStore(requireContext());
        recent = store.load();
        aiPicks = randomPicks();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context c = requireContext();
        Configuration.getInstance().load(c, c.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(userAgent(c));

        LinearLayout screen = new LinearLayout(c);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundColor(color(R.color.traveller_screen_bg));
        screen.addView(buildHeader(inflater, screen));

        body = new CoordinatorLayout(c);
        screen.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        body.addView(buildMapLayer(c), new CoordinatorLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        buildSheet(c, body);
        return screen;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (!catalogLoaded && !catalogLoading) {
            loadCatalog();
        } else {
            recompute();
            refreshMarkers();
            drawRoutes();
        }
        updateOriginMarker();
        renderAll();
        if (body != null) {
            body.post(this::restoreCamera);
        }
        if (hasLocationPermission()) {
            beginLocation();
        } else if (!askedPermissionThisRun) {
            askedPermissionThisRun = true;
            requestLocation(false);
        } else if (gpsStatus != GPS_DENIED) {
            gpsStatus = GPS_DENIED;
            renderAll();
        }
        if (store != null && store.restoreMillisLeft(System.currentTimeMillis()) > 0) {
            main.post(restoreTick);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) {
            map.onResume();
        }
        if (hasLocationPermission() && map != null) {
            // Location may have been turned on, or allowed, in the system settings meanwhile.
            beginLocation();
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
        main.removeCallbacks(searchRunnable);
        main.removeCallbacks(gpsSlowRunnable);
        main.removeCallbacks(restoreTick);
        if (catalogLoading) {
            // Answers to a fragment that is not added are dropped; load again when the tab returns.
            catalogLoading = false;
            catalogToken++;
        }
        if (map != null) {
            savedCenter = new GeoPoint(map.getMapCenter().getLatitude(), map.getMapCenter().getLongitude());
            savedZoom = map.getZoomLevelDouble();
        }
        if (locationOverlay != null) {
            locationOverlay.disableMyLocation();
            locationOverlay.disableFollowLocation();
            locationOverlay = null;
        }
        if (map != null) {
            map.onDetach();
            map = null;
        }
        eventsOverlay = null;
        originMarker = null;
        routeLines.clear();
        markers.clear();
        markerSignature = "";
        iconCache.clear();
        categoryChips.clear();
        searchInput = null;
        body = null;
        sheet = null;
        sheetBehavior = null;
        statusPill = null;
        pickBanner = null;
        locateFab = null;
        pickFab = null;
        fitFab = null;
        progress = null;
        controlsSection = noticeSection = navSection = insightSection = selectedSection = aiSection = null;
        nearbySection = recentSection = null;
        super.onDestroyView();
    }

    // ------------------------------------------------------------------ building the screen

    private View buildHeader(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent) {
        Context c = parent.getContext();
        LinearLayout header = new LinearLayout(c);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(color(R.color.traveller_screen_bg));

        View top = inflater.inflate(R.layout.layout_parity_header, header, false);
        top.findViewById(R.id.btnBack).setVisibility(View.GONE);
        ((TextView) top.findViewById(R.id.tvHeaderTitle)).setText(R.string.ix_map_title);
        TextView subtitle = top.findViewById(R.id.tvHeaderSubtitle);
        subtitle.setText(R.string.sm_subtitle);
        subtitle.setVisibility(View.VISIBLE);
        top.setPadding(top.getPaddingLeft(), top.getPaddingTop(), top.getPaddingRight(), dp(8));
        header.addView(top);

        // Search, as on the website: name, category or address.
        LinearLayout search = new LinearLayout(c);
        search.setOrientation(LinearLayout.HORIZONTAL);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setBackgroundResource(R.drawable.bg_search_bar);
        search.setPadding(dp(14), 0, dp(6), 0);
        ImageView icon = new ImageView(c);
        icon.setImageResource(R.drawable.ic_search);
        icon.setImageTintList(ColorStateList.valueOf(color(R.color.traveller_text_hint)));
        search.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        EditText input = new EditText(c);
        input.setBackground(null);
        input.setHint(R.string.sm_search_hint);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setTextSize(14f);
        input.setTextColor(color(R.color.traveller_text_dark));
        input.setHintTextColor(color(R.color.traveller_text_hint));
        input.setPadding(dp(10), dp(11), dp(4), dp(11));
        input.setText(query);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        search.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView clear = new ImageView(c);
        clear.setImageResource(R.drawable.ic_clear_search);
        clear.setImageTintList(ColorStateList.valueOf(color(R.color.traveller_text_hint)));
        clear.setPadding(dp(8), dp(8), dp(8), dp(8));
        clear.setContentDescription(getString(R.string.sm_clear_search));
        clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
        clear.setOnClickListener(v -> input.setText(""));
        search.addView(clear, new LinearLayout.LayoutParams(dp(36), dp(36)));
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString();
                clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                main.removeCallbacks(searchRunnable);
                main.postDelayed(searchRunnable, 250);
            }
        });
        input.setOnEditorActionListener((v, actionId, event) -> {
            hideKeyboard(v);
            if (sheetBehavior != null) {
                sheetBehavior.setState(BottomSheetBehavior.STATE_HALF_EXPANDED);
            }
            return true;
        });
        searchInput = input;
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(dp(20), 0, dp(20), 0);
        header.addView(search, slp);

        // Category chips; the dots match the pins, so the row is also the legend.
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout chips = new LinearLayout(c);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(dp(20), dp(10), dp(20), dp(10));
        scroll.addView(chips);
        for (String key : SmartMapData.FILTER_CATEGORIES) {
            TextView chip = UiKit.chip(c, getString(categoryChipLabel(key)), key.equals(category));
            chip.setTag(key);
            if (!SmartMapData.CAT_ALL.equals(key)) {
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(kindColor(key));
                dot.setStroke(dp(1.5f), Color.WHITE);
                dot.setBounds(0, 0, dp(10), dp(10));
                chip.setCompoundDrawablesRelative(dot, null, null, null);
                chip.setCompoundDrawablePadding(dp(6));
            }
            chip.setOnClickListener(v -> {
                category = key;
                activeAiKey = null;
                applyFilters();
            });
            categoryChips.add(chip);
            chips.addView(chip);
        }
        header.addView(scroll);
        return header;
    }

    private View buildMapLayer(@NonNull Context c) {
        FrameLayout layer = new FrameLayout(c);

        MapView mv = new MapView(c);
        mv.setTileSource(TILES);
        mv.setMultiTouchControls(true);
        mv.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        mv.setTilesScaledToDpi(true);
        mv.setMinZoomLevel(5.0);
        // Past the deepest tiles the map is blank, so stop "+" there.
        mv.setMaxZoomLevel((double) TILES.getMaximumZoomLevel());
        mv.getController().setZoom(7.0);
        mv.getController().setCenter(new GeoPoint(12.5657, 104.9910));
        mv.setContentDescription(getString(R.string.ix_map_title));
        layer.addView(mv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        map = mv;

        // Bottom of the overlay stack, so pins and routes get taps first.
        eventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (pickingOrigin) {
                    setManualOrigin(p);
                    return true;
                }
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                setManualOrigin(p);
                return true;
            }
        });
        mv.getOverlays().add(0, eventsOverlay);

        progress = new ProgressBar(c);
        progress.setIndeterminateTintList(ColorStateList.valueOf(color(R.color.traveller_navy)));
        progress.setVisibility(catalogLoading ? View.VISIBLE : View.GONE);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        plp.topMargin = dp(70);
        layer.addView(progress, plp);

        statusPill = UiKit.text(c, "", 12f, R.color.traveller_text_dark, true);
        statusPill.setBackground(rounded(color(R.color.traveller_card_bg), 16));
        statusPill.setElevation(dp(3));
        statusPill.setPadding(dp(12), dp(7), dp(12), dp(7));
        statusPill.setCompoundDrawablePadding(dp(6));
        statusPill.setOnClickListener(this::showOriginMenu);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        slp.setMargins(dp(12), dp(12), dp(12), 0);
        layer.addView(statusPill, slp);

        pickBanner = UiKit.text(c, getString(R.string.sm_pick_hint), 13f, R.color.traveller_text_dark, true);
        pickBanner.setTextColor(Color.WHITE);
        pickBanner.setBackground(rounded(color(R.color.traveller_navy), 18));
        pickBanner.setElevation(dp(4));
        pickBanner.setPadding(dp(14), dp(9), dp(14), dp(9));
        pickBanner.setVisibility(View.GONE);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        blp.topMargin = dp(56);
        layer.addView(pickBanner, blp);

        LinearLayout fabs = new LinearLayout(c);
        fabs.setOrientation(LinearLayout.VERTICAL);
        locateFab = fab(c, R.drawable.ic_my_location, R.string.sm_track_me, v -> onLocateClicked());
        pickFab = fab(c, R.drawable.ic_location_pin, R.string.sm_pick_origin, v -> togglePickOrigin());
        fitFab = fab(c, R.drawable.ic_compass, R.string.sm_fit_route, v -> fitRoute());
        fabs.addView(locateFab);
        fabs.addView(pickFab);
        fabs.addView(fitFab);
        fabs.addView(zoomControls(c, mv));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        flp.setMargins(0, dp(8), dp(10), 0);
        layer.addView(fabs, flp);
        return layer;
    }

    /** "+" over "−" in one white pill as wide as the round buttons above it. */
    private View zoomControls(Context c, MapView mv) {
        LinearLayout pill = new LinearLayout(c);
        pill.setOrientation(LinearLayout.VERTICAL);
        pill.setBackground(rounded(Color.WHITE, 20));
        pill.setElevation(dp(3));
        ImageButton in = zoomButton(c, R.drawable.ic_add, R.string.sm_zoom_in, v -> stepZoom(mv, 1));
        ImageButton out = zoomButton(c, R.drawable.ic_minus, R.string.sm_zoom_out, v -> stepZoom(mv, -1));
        pill.addView(in);
        View line = new View(c);
        line.setBackgroundColor(color(R.color.app_divider));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(24), dp(1));
        llp.gravity = Gravity.CENTER_HORIZONTAL;
        pill.addView(line, llp);
        pill.addView(out);
        // Dim a button once the map cannot zoom further that way.
        Runnable sync = () -> {
            in.setEnabled(mv.canZoomIn());
            in.setAlpha(mv.canZoomIn() ? 1f : 0.35f);
            out.setEnabled(mv.canZoomOut());
            out.setAlpha(mv.canZoomOut() ? 1f : 0.35f);
        };
        mv.addMapListener(new org.osmdroid.events.MapListener() {
            @Override
            public boolean onScroll(org.osmdroid.events.ScrollEvent event) {
                return false;
            }

            @Override
            public boolean onZoom(org.osmdroid.events.ZoomEvent event) {
                sync.run();
                return false;
            }
        });
        sync.run();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(8), dp(4), dp(4));
        pill.setLayoutParams(lp);
        return pill;
    }

    /**
     * One whole zoom level, applied at once. While the map follows GPS every location update
     * restarts the camera animation, which would cancel an animated zoom halfway.
     */
    private static void stepZoom(MapView mv, int delta) {
        double target = Math.round(mv.getZoomLevelDouble()) + delta;
        target = Math.max(mv.getMinZoomLevel(), Math.min(mv.getMaxZoomLevel(), target));
        mv.getController().setZoom(target);
    }

    private ImageButton zoomButton(Context c, @DrawableRes int icon, @StringRes int description,
                                   View.OnClickListener click) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(icon);
        b.setImageTintList(ColorStateList.valueOf(color(R.color.traveller_navy)));
        b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        b.setPadding(dp(10), dp(10), dp(10), dp(10));
        android.util.TypedValue ripple = new android.util.TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        b.setBackgroundResource(ripple.resourceId);
        b.setContentDescription(getString(description));
        b.setOnClickListener(click);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        return b;
    }

    private FloatingActionButton fab(Context c, int icon, @StringRes int description, View.OnClickListener click) {
        FloatingActionButton f = new FloatingActionButton(c);
        f.setSize(FloatingActionButton.SIZE_MINI);
        f.setImageResource(icon);
        f.setContentDescription(getString(description));
        f.setCompatElevation(dp(3));
        f.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        f.setLayoutParams(lp);
        styleFab(f, false);
        return f;
    }

    private void styleFab(@NonNull FloatingActionButton f, boolean active) {
        f.setBackgroundTintList(ColorStateList.valueOf(active ? color(R.color.traveller_navy) : Color.WHITE));
        f.setImageTintList(ColorStateList.valueOf(active ? Color.WHITE : color(R.color.traveller_navy)));
    }

    private void buildSheet(@NonNull Context c, @NonNull CoordinatorLayout parent) {
        NestedScrollView scroll = new NestedScrollView(c);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color(R.color.traveller_card_bg));
        float r = dp(24);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        scroll.setBackground(bg);
        scroll.setElevation(dp(16));
        scroll.setClipToPadding(false);

        LinearLayout content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(28));
        scroll.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        View handle = new View(c);
        handle.setBackground(rounded(color(R.color.app_handle_color), 3));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(40), dp(5));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = dp(10);
        content.addView(handle, hlp);

        controlsSection = section(c, content);
        noticeSection = section(c, content);
        navSection = section(c, content);
        insightSection = section(c, content);
        selectedSection = section(c, content);
        aiSection = section(c, content);
        nearbySection = section(c, content);
        recentSection = section(c, content);

        TextView credit = UiKit.caption(c, MAP_ATTRIBUTION);
        credit.setTextSize(10f);
        credit.setPadding(0, dp(10), 0, 0);
        content.addView(credit);

        BottomSheetBehavior<NestedScrollView> behavior = new BottomSheetBehavior<>();
        behavior.setHideable(false);
        behavior.setFitToContents(false);
        behavior.setHalfExpandedRatio(0.5f);
        behavior.setExpandedOffset(dp(40));
        behavior.setPeekHeight(dp(210));
        behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        behavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                if (newState == BottomSheetBehavior.STATE_COLLAPSED || newState == BottomSheetBehavior.STATE_HALF_EXPANDED) {
                    applyCenterOffset();
                }
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
            }
        });
        CoordinatorLayout.LayoutParams lp = new CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        lp.setBehavior(behavior);
        parent.addView(scroll, lp);
        sheet = scroll;
        sheetBehavior = behavior;
    }

    private LinearLayout section(Context c, LinearLayout parent) {
        LinearLayout s = new LinearLayout(c);
        s.setOrientation(LinearLayout.VERTICAL);
        parent.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return s;
    }

    // ------------------------------------------------------------------ camera

    private void restoreCamera() {
        if (map == null) {
            return;
        }
        applyCenterOffset();
        if (savedCenter != null) {
            map.getController().setZoom(savedZoom);
            map.getController().setCenter(savedCenter);
        } else if (source == SRC_GPS && lastFix != null) {
            map.getController().setZoom(15.0);
            map.getController().setCenter(lastFix);
        } else {
            fitBox(new BoundingBox(KH_NORTH, KH_EAST, KH_SOUTH, KH_WEST), false);
        }
    }

    /** Height of the map the sheet covers, capped so the map keeps at least 40%. */
    private int coveredHeight() {
        if (map == null || body == null || sheet == null) {
            return 0;
        }
        int h = map.getHeight();
        int covered = Math.max(0, body.getHeight() - sheet.getTop());
        return Math.min(covered, (int) (h * 0.6f));
    }

    /**
     * Centers the camera in the part of the map above the sheet. The point now at the new
     * center stays where it is on screen, so the map does not jump.
     */
    private void applyCenterOffset() {
        if (map == null || map.getHeight() == 0) {
            return;
        }
        int offset = -coveredHeight() / 2;
        if (offset == map.getMapCenterOffsetY()) {
            return;
        }
        IGeoPoint keep = map.getProjection().fromPixels(map.getWidth() / 2, map.getHeight() / 2 + offset);
        map.setMapCenterOffset(0, offset);
        map.setExpectedCenter(keep);
        map.invalidate();
    }

    /** Shows the whole box in the part of the map the sheet leaves visible. */
    private void fitBox(@NonNull BoundingBox box, boolean animate) {
        if (map == null) {
            return;
        }
        if (map.getWidth() == 0 || map.getHeight() == 0) {
            map.post(() -> fitBox(box, animate));
            return;
        }
        applyCenterOffset();
        int pad = dp(40);
        int w = Math.max(1, map.getWidth() - 2 * pad - dp(48));
        int h = Math.max(1, map.getHeight() - coveredHeight() - 2 * pad);
        double zoom = MapView.getTileSystem().getBoundingBoxZoom(box, w, h);
        if (Double.isNaN(zoom) || Double.isInfinite(zoom)) {
            zoom = 15;
        }
        zoom = Math.max(5, Math.min(17, zoom));
        GeoPoint center = box.getCenterWithDateLine();
        if (animate) {
            map.getController().animateTo(center, zoom, 700L);
        } else {
            map.getController().setZoom(zoom);
            map.getController().setCenter(center);
        }
    }

    private void flyTo(double lat, double lng, double minZoom) {
        if (map == null) {
            return;
        }
        if (locationOverlay != null) {
            locationOverlay.disableFollowLocation();
        }
        applyCenterOffset();
        map.getController().animateTo(new GeoPoint(lat, lng), Math.max(map.getZoomLevelDouble(), minZoom), 650L);
    }

    // ------------------------------------------------------------------ data

    private void loadCatalog() {
        catalogLoading = true;
        catalogError = null;
        pendingLoads = 2;
        final int token = ++catalogToken;
        if (progress != null) {
            progress.setVisibility(View.VISIBLE);
        }
        final List<MapPlace> places = new ArrayList<>();
        final List<MapPlace> businesses = new ArrayList<>();
        final boolean[] anyOk = {false};
        Map<String, String> pq = new HashMap<>();
        pq.put("per_page", "100");
        pq.put("sort_by", "popular");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPlacesJson(pq), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                anyOk[0] = true;
                for (JsonObject p : Json.list(JsonCall.data(body), "places", "data")) {
                    MapPlace m = SmartMapData.fromCatalogPlace(p);
                    if (m != null) {
                        places.add(m);
                    }
                }
                catalogDone(token, places, businesses, anyOk[0]);
            }

            @Override
            public void onError(@NonNull String message) {
                catalogDone(token, places, businesses, anyOk[0]);
            }
        });
        Map<String, String> bq = new HashMap<>();
        bq.put("per_page", "50");
        bq.put("sort", "rating");
        JsonCall.enqueue(this, ApiClient.getTravelApi().getBusinesses(bq), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                anyOk[0] = true;
                for (JsonObject b : Json.list(JsonCall.data(body), "businesses", "data")) {
                    MapPlace m = SmartMapData.fromBusiness(b);
                    if (m != null) {
                        businesses.add(m);
                    }
                }
                catalogDone(token, places, businesses, anyOk[0]);
            }

            @Override
            public void onError(@NonNull String message) {
                catalogDone(token, places, businesses, anyOk[0]);
            }
        });
        renderAll();
    }

    private void catalogDone(int token, List<MapPlace> places, List<MapPlace> businesses, boolean anyOk) {
        if (token != catalogToken || --pendingLoads > 0) {
            return;
        }
        catalogLoading = false;
        catalogLoaded = true;
        catalog.clear();
        catalog.addAll(places);
        catalog.addAll(businesses);
        catalogError = !anyOk && catalog.isEmpty() ? getStringSafe(R.string.sm_catalog_error) : null;
        if (progress != null) {
            progress.setVisibility(View.GONE);
        }
        recompute();
        refreshMarkers();
        renderAll();
        loadNearbyOsm();
        trySpotlight();
    }

    /** Named OpenStreetMap spots within 5 km of the start point, through the Overpass API. */
    private void loadNearbyOsm() {
        String key = SmartMapData.overpassKey(originLat, originLng);
        if (key.equals(osmKey)) {
            return;
        }
        osmKey = key;
        List<MapPlace> cached = OSM_CACHE.get(key);
        if (cached != null) {
            osm.clear();
            osm.addAll(cached);
            recompute();
            refreshMarkers();
            renderAll();
            return;
        }
        final int token = ++osmToken;
        final double lat = originLat;
        final double lng = originLng;
        final OkHttpClient client = http(requireContext());
        osmLoading = true;
        renderControls();
        IO.execute(() -> {
            List<MapPlace> found = null;
            try {
                Request request = new Request.Builder()
                        .url("https://overpass-api.de/api/interpreter")
                        .post(new FormBody.Builder().add("data", SmartMapData.overpassQuery(lat, lng, OSM_RADIUS_M)).build())
                        .build();
                try (Response response = client.newCall(request).execute()) {
                    ResponseBody rb = response.body();
                    if (response.isSuccessful() && rb != null) {
                        found = SmartMapData.parseOverpass(rb.string());
                    }
                }
            } catch (Exception ignored) {
                // Nearby spots are extra: the catalog stays on the map.
            }
            final List<MapPlace> result = found;
            main.post(() -> {
                if (token != osmToken) {
                    return;
                }
                osmLoading = false;
                if (result != null) {
                    OSM_CACHE.put(key, result);
                    osm.clear();
                    osm.addAll(result);
                } else {
                    osmKey = null; // try again on the next move
                }
                recompute();
                refreshMarkers();
                renderAll();
            });
        });
    }

    /** Merges, ranks by distance from the start point, and filters. */
    private void recompute() {
        ranked = SmartMapData.rank(SmartMapData.merge(catalog, osm), originLat, originLng);
        rankedLat = originLat;
        rankedLng = originLng;
        filtered = SmartMapData.filter(ranked, category, radiusKm, query);
    }

    private void applyFilters() {
        filtered = SmartMapData.filter(ranked, category, radiusKm, query);
        nearbyShown = NEARBY_PAGE;
        for (TextView chip : categoryChips) {
            UiKit.setChipSelected(chip, category.equals(chip.getTag()));
        }
        refreshMarkers();
        renderAll();
    }

    private boolean hasActiveFilters() {
        return !query.trim().isEmpty() || !SmartMapData.CAT_ALL.equals(category) || radiusKm > 0 || activeAiKey != null;
    }

    private void clearFilters() {
        query = "";
        category = SmartMapData.CAT_ALL;
        radiusKm = 0;
        activeAiKey = null;
        insight = null;
        if (searchInput != null) {
            searchInput.setText("");
        }
        applyFilters();
    }

    private double distanceTo(@NonNull MapPlace p) {
        return TravelEstimates.straightLineKm(originLat, originLng, p.lat, p.lng);
    }

    // ------------------------------------------------------------------ markers and routes

    private void refreshMarkers() {
        if (map == null) {
            return;
        }
        List<MapPlace> show = new ArrayList<>();
        for (Ranked r : filtered) {
            if (show.size() >= MARKER_LIMIT) {
                break;
            }
            show.add(r.place);
        }
        for (MapPlace extra : new MapPlace[]{selected, navTarget}) {
            if (extra != null && !containsId(show, extra.id)) {
                show.add(extra);
            }
        }
        StringBuilder sig = new StringBuilder();
        for (MapPlace p : show) {
            sig.append(p.id).append(',');
        }
        if (sig.toString().equals(markerSignature)) {
            restyleMarkers();
            return;
        }
        markerSignature = sig.toString();
        for (Marker m : markers.values()) {
            map.getOverlays().remove(m);
        }
        markers.clear();
        for (MapPlace p : show) {
            Marker m = new Marker(map);
            m.setPosition(new GeoPoint(p.lat, p.lng));
            m.setTitle(p.name);
            m.setInfoWindow(null);
            m.setOnMarkerClickListener((marker, mapView) -> {
                selectPlace(p, true);
                return true;
            });
            styleMarker(m, p);
            markers.put(p.id, m);
            map.getOverlays().add(m);
        }
        bringToFront();
        map.invalidate();
    }

    private static boolean containsId(List<MapPlace> list, String id) {
        for (MapPlace p : list) {
            if (p.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private boolean isHighlighted(@NonNull MapPlace p) {
        return (selected != null && selected.id.equals(p.id)) || (navTarget != null && navTarget.id.equals(p.id));
    }

    private void styleMarker(@NonNull Marker m, @NonNull MapPlace p) {
        if (isHighlighted(p)) {
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            m.setIcon(pinIcon(p.categoryKey));
        } else {
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            m.setIcon(dotIcon(p.categoryKey, SmartMapData.SOURCE_OSM.equals(p.source)));
        }
    }

    private void restyleMarkers() {
        if (map == null) {
            return;
        }
        for (Map.Entry<String, Marker> e : markers.entrySet()) {
            MapPlace p = findPlace(e.getKey());
            if (p != null) {
                styleMarker(e.getValue(), p);
            }
        }
        bringToFront();
        map.invalidate();
    }

    @Nullable
    private MapPlace findPlace(String id) {
        if (selected != null && selected.id.equals(id)) return selected;
        if (navTarget != null && navTarget.id.equals(id)) return navTarget;
        for (Ranked r : ranked) {
            if (r.place.id.equals(id)) {
                return r.place;
            }
        }
        return null;
    }

    /** Selected pins, then the start point and the traveller's dot, above everything else. */
    private void bringToFront() {
        if (map == null) {
            return;
        }
        List<Overlay> overlays = map.getOverlays();
        for (MapPlace p : new MapPlace[]{navTarget, selected}) {
            Marker m = p == null ? null : markers.get(p.id);
            if (m != null) {
                overlays.remove(m);
                overlays.add(m);
            }
        }
        if (originMarker != null) {
            overlays.remove(originMarker);
            overlays.add(originMarker);
        }
        if (locationOverlay != null) {
            overlays.remove(locationOverlay);
            overlays.add(locationOverlay);
        }
    }

    private void updateOriginMarker() {
        if (map == null) {
            return;
        }
        if (source == SRC_GPS) {
            if (originMarker != null) {
                map.getOverlays().remove(originMarker);
                originMarker = null;
            }
        } else {
            if (originMarker == null) {
                originMarker = new Marker(map);
                originMarker.setInfoWindow(null);
                originMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
                originMarker.setIcon(new BitmapDrawable(getResources(), userDot(false)));
                originMarker.setOnMarkerClickListener((m, mv) -> {
                    showOriginMenu(statusPill != null ? statusPill : mv);
                    return true;
                });
                map.getOverlays().add(originMarker);
            }
            originMarker.setPosition(new GeoPoint(originLat, originLng));
            bringToFront();
        }
        map.invalidate();
    }

    @Nullable
    private SmartRouting.Result effectiveRoutes() {
        return SmartRouting.applySpeed(routeResult, mode.allowsCustomSpeed() ? customSpeed : 0);
    }

    private void drawRoutes() {
        if (map == null) {
            return;
        }
        for (Polyline l : routeLines) {
            map.getOverlays().remove(l);
        }
        routeLines.clear();
        SmartRouting.Result eff = effectiveRoutes();
        if (eff == null || navTarget == null) {
            updateFabs();
            map.invalidate();
            return;
        }
        SmartRouting.Route active = eff.byId(selectedRouteId);
        int at = eventsOverlay != null ? map.getOverlays().indexOf(eventsOverlay) + 1 : 0;
        for (SmartRouting.Route r : eff.routes) {
            if (r == active) {
                continue;
            }
            Polyline alt = line(r, ROUTE_ALT, 5);
            alt.setOnClickListener((polyline, mapView, eventPos) -> {
                selectedRouteId = r.id;
                drawRoutes();
                renderNav();
                return true;
            });
            map.getOverlays().add(at++, alt);
            routeLines.add(alt);
        }
        if (active != null) {
            Polyline casing = line(active, Color.WHITE, 10);
            Polyline top = line(active, color(R.color.traveller_navy), 6);
            if (active.provider == SmartRouting.Provider.OFFLINE) {
                top.getOutlinePaint().setPathEffect(new DashPathEffect(new float[]{dp(10), dp(8)}, 0));
            }
            map.getOverlays().add(at++, casing);
            map.getOverlays().add(at, top);
            routeLines.add(casing);
            routeLines.add(top);
        }
        updateFabs();
        map.invalidate();
    }

    private Polyline line(SmartRouting.Route r, @ColorInt int colour, float widthDp) {
        Polyline l = new Polyline(map);
        List<GeoPoint> pts = new ArrayList<>(r.points.size());
        for (double[] p : r.points) {
            pts.add(new GeoPoint(p[0], p[1]));
        }
        l.setPoints(pts);
        Paint paint = l.getOutlinePaint();
        paint.setColor(colour);
        paint.setStrokeWidth(dp(widthDp));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setAntiAlias(true);
        l.setInfoWindow(null);
        return l;
    }

    private void fitRoute() {
        SmartRouting.Result eff = effectiveRoutes();
        SmartRouting.Route active = eff == null ? null : eff.byId(selectedRouteId);
        if (active == null || navTarget == null) {
            return;
        }
        List<GeoPoint> pts = new ArrayList<>();
        for (double[] p : active.points) {
            pts.add(new GeoPoint(p[0], p[1]));
        }
        pts.add(new GeoPoint(originLat, originLng));
        pts.add(new GeoPoint(navTarget.lat, navTarget.lng));
        if (locationOverlay != null) {
            locationOverlay.disableFollowLocation();
        }
        fitBox(BoundingBox.fromGeoPoints(pts), true);
    }

    // ------------------------------------------------------------------ icons

    @ColorInt
    private int kindColor(@NonNull String category) {
        switch (category) {
            case SmartMapData.CAT_CAFE: return 0xFF92400E;
            case SmartMapData.CAT_RESTAURANT: return 0xFFDC2626;
            case SmartMapData.CAT_HOTEL: return 0xFFD97706;
            case SmartMapData.CAT_TEMPLE: return 0xFF7C3AED;
            case SmartMapData.CAT_PARK: return 0xFF16A34A;
            default: return color(R.color.traveller_navy);
        }
    }

    /** Ringed dot; OpenStreetMap spots are a little smaller than catalog places. */
    private Drawable dotIcon(String category, boolean small) {
        String key = "dot:" + category + small;
        Drawable cached = iconCache.get(key);
        if (cached != null) {
            return cached;
        }
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(kindColor(category));
        d.setStroke(dp(small ? 2f : 2.5f), Color.WHITE);
        int size = dp(small ? 14 : 18);
        d.setSize(size, size);
        d.setBounds(0, 0, size, size);
        iconCache.put(key, d);
        return d;
    }

    private Drawable pinIcon(String category) {
        String key = "pin:" + category;
        Drawable cached = iconCache.get(key);
        if (cached != null) {
            return cached;
        }
        Drawable d = ContextCompat.getDrawable(requireContext(), R.drawable.ic_location_pin);
        if (d == null) {
            return dotIcon(category, false);
        }
        d = DrawableCompat.wrap(d.mutate());
        DrawableCompat.setTint(d, kindColor(category));
        int size = dp(44);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        d.setBounds(0, 0, size, size);
        d.draw(canvas);
        Drawable out = new BitmapDrawable(getResources(), bitmap);
        iconCache.put(key, out);
        return out;
    }

    /** The traveller's dot (blue with a white ring); with a heading, a pointer on top. */
    private Bitmap userDot(boolean heading) {
        int size = dp(heading ? 34 : 24);
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx = size / 2f;
        if (heading) {
            Path arrow = new Path();
            arrow.moveTo(cx, 0);
            arrow.lineTo(cx + dp(7), dp(10));
            arrow.lineTo(cx - dp(7), dp(10));
            arrow.close();
            p.setColor(BLUE);
            cv.drawPath(arrow, p);
        }
        float r = dp(11);
        p.setColor(0x33000000);
        cv.drawCircle(cx, cx + dp(1), r, p);
        p.setColor(Color.WHITE);
        cv.drawCircle(cx, cx, r, p);
        p.setColor(BLUE);
        cv.drawCircle(cx, cx, r - dp(3.5f), p);
        return b;
    }

    // ------------------------------------------------------------------ location

    /** osmdroid's location layer, telling the screen about each fix and follow-mode change. */
    private final class TrackingOverlay extends MyLocationNewOverlay {
        TrackingOverlay(IMyLocationProvider provider, MapView mapView) {
            super(provider, mapView);
        }

        @Override
        public void onLocationChanged(Location location, IMyLocationProvider source) {
            super.onLocationChanged(location, source);
            if (location != null) {
                final double lat = location.getLatitude();
                final double lng = location.getLongitude();
                main.post(() -> onFix(lat, lng));
            }
        }

        @Override
        public void enableFollowLocation() {
            super.enableFollowLocation();
            main.post(SmartMapFragment.this::updateFabs);
        }

        @Override
        public void disableFollowLocation() {
            super.disableFollowLocation();
            main.post(SmartMapFragment.this::updateFabs);
        }
    }

    private boolean hasLocationPermission() {
        Context c = getContext();
        return c != null && (ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }

    private boolean locationEnabled() {
        Context c = getContext();
        LocationManager lm = c == null ? null : (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        return lm != null && LocationManagerCompat.isLocationEnabled(lm);
    }

    private void requestLocation(boolean byUser) {
        userAskedPermission = byUser;
        permissionPending = true;
        permissionAskedAt = SystemClock.elapsedRealtime();
        locationPermission.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    /** Starts (or resumes) live location updates when allowed and switched on. */
    private void beginLocation() {
        if (map == null || !hasLocationPermission()) {
            return;
        }
        if (!locationEnabled()) {
            if (gpsStatus != GPS_OFF) {
                gpsStatus = GPS_OFF;
                renderAll();
            }
            trySpotlight();
            return;
        }
        if (locationOverlay == null) {
            GpsMyLocationProvider provider = new GpsMyLocationProvider(requireContext());
            provider.setLocationUpdateMinTime(1000);
            provider.setLocationUpdateMinDistance(0);
            provider.addLocationSource(LocationManager.NETWORK_PROVIDER);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                provider.addLocationSource(LocationManager.FUSED_PROVIDER);
            }
            TrackingOverlay overlay = new TrackingOverlay(provider, map);
            overlay.setPersonIcon(userDot(false));
            overlay.setDirectionIcon(userDot(true));
            overlay.setPersonAnchor(0.5f, 0.5f);
            overlay.setDirectionAnchor(0.5f, 0.5f);
            overlay.setDrawAccuracyEnabled(true);
            overlay.setEnableAutoStop(true);
            locationOverlay = overlay;
            map.getOverlays().add(overlay);
        }
        locationOverlay.enableMyLocation();
        if (gpsStatus != GPS_READY) {
            gpsStatus = GPS_DETECTING;
            main.removeCallbacks(gpsSlowRunnable);
            main.postDelayed(gpsSlowRunnable, GPS_SLOW_MS);
            renderAll();
        }
        seedLastKnown();
    }

    /** The newest fix any provider already has, so the dot shows before the first fresh fix. */
    private void seedLastKnown() {
        Context c = getContext();
        LocationManager lm = c == null ? null : (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null || locationOverlay == null) {
            return;
        }
        Location best = null;
        for (String provider : lm.getProviders(true)) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) {
                    best = l;
                }
            } catch (SecurityException | IllegalArgumentException ignored) {
                // provider not allowed with the granted permission
            }
        }
        if (best != null && System.currentTimeMillis() - best.getTime() < TimeUnit.MINUTES.toMillis(5)) {
            IMyLocationProvider provider = locationOverlay.getMyLocationProvider();
            if (provider instanceof GpsMyLocationProvider) {
                ((GpsMyLocationProvider) provider).onLocationChanged(best);
            }
        }
    }

    private void onFix(double lat, double lng) {
        if (!isAdded()) {
            return;
        }
        main.removeCallbacks(gpsSlowRunnable);
        boolean wasReady = gpsStatus == GPS_READY;
        gpsStatus = GPS_READY;
        lastFix = new GeoPoint(lat, lng);
        if (!inServiceArea(lat, lng)) {
            // Far from Cambodia (an emulator in California, a trip abroad): keep the city start.
            if (!wasReady) {
                renderAll();
            }
            trySpotlight();
            return;
        }
        if (autoGps && source != SRC_GPS) {
            source = SRC_GPS;
            setOrigin(lat, lng, true);
            if (map != null) {
                applyCenterOffset();
                map.getController().animateTo(lastFix, Math.max(map.getZoomLevelDouble(), 15.0), 800L);
                if (locationOverlay != null && navTarget == null) {
                    locationOverlay.enableFollowLocation();
                }
            }
        } else if (source == SRC_GPS) {
            setOrigin(lat, lng, false);
        } else if (!wasReady) {
            renderAll();
        }
        trySpotlight();
    }

    /**
     * Moves the start point. Distances and the list follow after real moves; while navigating
     * with live GPS the route is fetched again every 150 m (at most every 15 s).
     */
    private void setOrigin(double lat, double lng, boolean userChange) {
        originLat = lat;
        originLng = lng;
        updateOriginMarker();
        boolean moved = Double.isNaN(rankedLat)
                || TravelEstimates.straightLineKm(rankedLat, rankedLng, lat, lng) > REFRESH_MOVE_KM;
        if (userChange || moved) {
            recompute();
            refreshMarkers();
            renderAll();
            loadNearbyOsm();
        }
        if (navTarget != null) {
            boolean farEnough = TravelEstimates.straightLineKm(routeOriginLat, routeOriginLng, lat, lng) > REROUTE_MOVE_KM;
            if (userChange || (farEnough && SystemClock.elapsedRealtime() - routeAt > REROUTE_MIN_MS)) {
                fitRoutePending = userChange;
                computeRoute();
            }
        }
    }

    private void onLocateClicked() {
        if (locationOverlay != null && locationOverlay.isFollowLocationEnabled()) {
            locationOverlay.disableFollowLocation();
            return;
        }
        useGps();
    }

    /** "Use my live GPS": start point follows the traveller, and the map follows too. */
    private void useGps() {
        autoGps = true;
        pickingOrigin = false;
        if (!hasLocationPermission()) {
            requestLocation(true);
            return;
        }
        if (!locationEnabled()) {
            gpsStatus = GPS_OFF;
            renderAll();
            openLocationSettings();
            return;
        }
        beginLocation();
        if (lastFix != null && gpsStatus == GPS_READY && inServiceArea(lastFix.getLatitude(), lastFix.getLongitude())) {
            source = SRC_GPS;
            setOrigin(lastFix.getLatitude(), lastFix.getLongitude(), true);
            if (map != null) {
                applyCenterOffset();
                map.getController().animateTo(lastFix, Math.max(map.getZoomLevelDouble(), 16.0), 650L);
            }
            if (locationOverlay != null) {
                locationOverlay.enableFollowLocation();
            }
            ActionMessage.showInfo(this, getString(R.string.sm_follow_on));
        } else if (lastFix != null && gpsStatus == GPS_READY) {
            ActionMessage.showInfo(this, getString(R.string.sm_gps_outside, originName()));
        } else {
            ActionMessage.showInfo(this, getString(R.string.sm_status_detecting));
        }
        renderAll();
    }

    private void usePreset(@NonNull SmartMapData.Preset preset) {
        autoGps = false;
        pickingOrigin = false;
        source = SRC_PRESET;
        if (locationOverlay != null) {
            locationOverlay.disableFollowLocation();
        }
        setOrigin(preset.lat, preset.lng, true);
        flyTo(preset.lat, preset.lng, 13.0);
        renderAll();
    }

    private void setManualOrigin(@NonNull GeoPoint p) {
        autoGps = false;
        pickingOrigin = false;
        source = SRC_MANUAL;
        if (locationOverlay != null) {
            locationOverlay.disableFollowLocation();
        }
        setOrigin(p.getLatitude(), p.getLongitude(), true);
        ActionMessage.showInfo(this, getString(R.string.sm_pick_set));
        renderAll();
    }

    private void togglePickOrigin() {
        pickingOrigin = !pickingOrigin;
        if (pickingOrigin && sheetBehavior != null) {
            sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        }
        renderStatus();
        updateFabs();
    }

    private void openLocationSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        } catch (android.content.ActivityNotFoundException ignored) {
            // no settings screen on this device
        }
    }

    private void openAppSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().getPackageName(), null)));
        } catch (android.content.ActivityNotFoundException ignored) {
            // no settings screen on this device
        }
    }

    @NonNull
    private String originName() {
        if (source == SRC_GPS) {
            return getString(R.string.sm_origin_gps);
        }
        if (source == SRC_MANUAL) {
            return getString(R.string.sm_status_pin);
        }
        SmartMapData.Preset p = SmartMapData.presetAt(originLat, originLng);
        return p != null ? p.name : getString(R.string.sm_status_city);
    }

    @ColorInt
    private int sourceColor() {
        return source == SRC_GPS ? 0xFF10B981 : source == SRC_MANUAL ? BLUE : 0xFFF59E0B;
    }

    private void showOriginMenu(@NonNull View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(0, 1, 0, R.string.sm_origin_use_gps);
        menu.getMenu().add(0, 2, 1, R.string.sm_origin_pick_map);
        for (int i = 0; i < SmartMapData.PRESETS.size(); i++) {
            menu.getMenu().add(1, 100 + i, 2 + i, SmartMapData.PRESETS.get(i).name);
        }
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) {
                useGps();
            } else if (id == 2) {
                if (!pickingOrigin) {
                    togglePickOrigin();
                }
            } else if (id >= 100) {
                usePreset(SmartMapData.PRESETS.get(id - 100));
            }
            return true;
        });
        menu.show();
    }

    private void showRadiusMenu(@NonNull View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        for (int i = 0; i < SmartMapData.RADIUS_OPTIONS_KM.length; i++) {
            menu.getMenu().add(0, i, i, radiusLabel(SmartMapData.RADIUS_OPTIONS_KM[i]));
        }
        menu.setOnMenuItemClickListener(item -> {
            radiusKm = SmartMapData.RADIUS_OPTIONS_KM[item.getItemId()];
            applyFilters();
            return true;
        });
        menu.show();
    }

    private String radiusLabel(int km) {
        return km == 0 ? getString(R.string.sm_radius_all) : getString(R.string.sm_radius_km, km);
    }

    // ------------------------------------------------------------------ selection, AI picks, navigation

    private void selectPlace(@Nullable MapPlace p, boolean fly) {
        selected = p;
        if (p != null && store != null) {
            recent = store.record(p, RecentPlacesStore.VIEWED);
        }
        refreshMarkers();
        if (p != null && fly) {
            flyTo(p.lat, p.lng, 14.0);
        }
        renderAll();
        if (p != null) {
            revealSheetTop();
        }
    }

    private void startNavigation(@NonNull MapPlace p) {
        selected = p;
        navTarget = p;
        routeResult = null;
        selectedRouteId = null;
        if (store != null) {
            recent = store.record(p, RecentPlacesStore.NAVIGATED);
        }
        refreshMarkers();
        fitRoutePending = true;
        computeRoute();
        renderAll();
        revealSheetTop();
    }

    private void stopNavigation() {
        navTarget = null;
        routeResult = null;
        selectedRouteId = null;
        routing = false;
        routeToken++;
        drawRoutes();
        refreshMarkers();
        renderAll();
    }

    private void computeRoute() {
        if (navTarget == null || getContext() == null) {
            return;
        }
        final int token = ++routeToken;
        final SmartRouting.Mode m = mode;
        final double oLat = originLat, oLng = originLng, dLat = navTarget.lat, dLng = navTarget.lng;
        routing = true;
        routeOriginLat = oLat;
        routeOriginLng = oLng;
        routeAt = SystemClock.elapsedRealtime();
        final OkHttpClient client = http(requireContext());
        renderNav();
        IO.execute(() -> {
            SmartRouting.Result r = SmartRouting.fetch(client, m, oLat, oLng, dLat, dLng);
            main.post(() -> onRoute(token, r));
        });
    }

    private void onRoute(int token, @NonNull SmartRouting.Result r) {
        if (token != routeToken || navTarget == null) {
            return;
        }
        routing = false;
        routeResult = r;
        SmartRouting.Route preferred = r.preferred();
        selectedRouteId = preferred != null ? preferred.id : null;
        drawRoutes();
        renderNav();
        if (fitRoutePending) {
            fitRoutePending = false;
            fitRoute();
        }
    }

    private void setMode(@NonNull SmartRouting.Mode m) {
        if (m == mode) {
            return;
        }
        mode = m;
        customSpeed = 0;
        fitRoutePending = false;
        computeRoute();
        drawRoutes();
    }

    private void trySpotlight() {
        if (spotlightDone || !catalogLoaded || permissionPending || gpsStatus == GPS_DETECTING || ranked.isEmpty()) {
            return;
        }
        spotlightDone = true;
        if (selected == null) {
            pickRandomSpotlight(false);
        }
    }

    /** A random spot within 15 km (else among the nearest), as the website shows on open. */
    private void pickRandomSpotlight(boolean fly) {
        // Follow the category, distance and search filters; with nothing matching, use every place.
        List<Ranked> source = filtered.isEmpty() ? ranked : filtered;
        if (source.isEmpty()) {
            return;
        }
        List<Ranked> pool = new ArrayList<>();
        for (Ranked r : source) {
            if (r.distanceKm <= 15 && pool.size() < 15) {
                pool.add(r);
            }
        }
        if (pool.isEmpty()) {
            pool.addAll(source.subList(0, Math.min(15, source.size())));
        }
        Ranked pick = pool.get(random.nextInt(pool.size()));
        selected = pick.place;
        // No insight box: the selected place's card already shows the same name, distance and rating.
        insight = null;
        refreshMarkers();
        if (fly) {
            flyTo(pick.place.lat, pick.place.lng, 14.0);
        }
        renderAll();
    }

    /** "4.3", or empty without a rating; shown next to a star icon. */
    private static String ratingText(double rating) {
        return rating > 0 ? String.format(Locale.US, "%.1f", rating) : "";
    }

    private List<AiPick> randomPicks() {
        List<AiPick> pool = new ArrayList<>(AI_POOL);
        Collections.shuffle(pool, random);
        return new ArrayList<>(pool.subList(0, 5));
    }

    /** The website's AI pick rules, one by one. */
    private void onAiPick(@NonNull AiPick rec) {
        activeAiKey = rec.key;
        if ("random_discovery".equals(rec.key)) {
            List<Ranked> pool = ranked.subList(0, Math.min(20, ranked.size()));
            if (pool.isEmpty()) {
                insight = new String[]{getString(R.string.sm_ins_none_title), getString(R.string.sm_ins_none_body)};
                renderAll();
                return;
            }
            Ranked pick = pool.get(random.nextInt(pool.size()));
            setFilters(SmartMapData.CAT_ALL, 0);
            // The picked place's card says it all; no insight box repeating it.
            insight = null;
            selectPlace(pick.place, true);
            return;
        }
        if ("fastest_route".equals(rec.key)) {
            MapPlace target = selected != null ? selected : navTarget != null ? navTarget
                    : !filtered.isEmpty() ? filtered.get(0).place : !ranked.isEmpty() ? ranked.get(0).place : null;
            if (target == null) {
                insight = new String[]{getString(R.string.sm_ins_no_dest_title), getString(R.string.sm_ins_no_dest_body)};
                renderAll();
                return;
            }
            mode = SmartRouting.Mode.CAR;
            customSpeed = 0;
            insight = new String[]{getString(R.string.sm_ins_fastest_title, target.name),
                    getString(R.string.sm_ins_fastest_body, SmartMapData.formatDistance(distanceTo(target)))};
            startNavigation(target);
            return;
        }
        if ("attractions_5km".equals(rec.key)) {
            setFilters(SmartMapData.CAT_ALL, 5);
            List<Ranked> near = new ArrayList<>();
            for (Ranked r : ranked) {
                if (r.distanceKm <= 5 && SmartMapData.matchesCategory(r.place, SmartMapData.CAT_ATTRACTION_OR_TEMPLE)) {
                    near.add(r);
                }
            }
            if (near.isEmpty()) {
                insight = new String[]{getString(R.string.sm_ins_attr_none_title), getString(R.string.sm_ins_attr_none_body)};
                applyFilters();
                return;
            }
            Ranked top = near.get(0);
            double best = Double.NEGATIVE_INFINITY;
            for (Ranked r : near) {
                double score = (r.place.rating > 0 ? r.place.rating : 4.0) - r.distanceKm * 0.15;
                if (score > best) {
                    best = score;
                    top = r;
                }
            }
            insight = new String[]{getString(R.string.sm_ins_attr_found, near.size()),
                    getString(R.string.sm_ins_attr_top, top.place.name, SmartMapData.formatDistance(top.distanceKm)),
                    ratingText(top.place.rating)};
            applyFilters();
            selectPlace(top.place, true);
            return;
        }
        String cat = rec.category == null ? SmartMapData.CAT_ALL : rec.category;
        setFilters(cat, 0);
        List<Ranked> matches = new ArrayList<>();
        for (Ranked r : ranked) {
            if (cat.equals(r.place.categoryKey)) {
                matches.add(r);
            }
        }
        if (matches.isEmpty()) {
            insight = new String[]{getString(R.string.sm_ins_none_found_title, getString(rec.label)),
                    getString(R.string.sm_ins_none_found_body)};
            applyFilters();
            return;
        }
        Ranked bestPick = matches.get(0);
        if (!"nearest_cafe".equals(rec.key)) {
            // Best rated of the six nearest within 10 km, nearer first on a tie. With nothing that
            // close, the nearest match stays the pick, never a better-rated one far away.
            for (Ranked r : matches.subList(0, Math.min(6, matches.size()))) {
                if (r.distanceKm > AI_PICK_RADIUS_KM) {
                    break;
                }
                double a = r.place.rating > 0 ? r.place.rating : 4.2;
                double b = bestPick.place.rating > 0 ? bestPick.place.rating : 4.2;
                if (a > b) {
                    bestPick = r;
                }
            }
        }
        // The picked place's card shows its name, distance and rating; no insight box repeating it.
        insight = null;
        applyFilters();
        selectPlace(bestPick.place, true);
    }

    /** Sets category and radius and clears the search, as the AI picks do. */
    private void setFilters(@NonNull String cat, int radius) {
        category = cat;
        radiusKm = radius;
        query = "";
        if (searchInput != null && searchInput.getText().length() > 0) {
            searchInput.setText("");
            main.removeCallbacks(searchRunnable);
        }
        filtered = SmartMapData.filter(ranked, category, radiusKm, query);
        for (TextView chip : categoryChips) {
            UiKit.setChipSelected(chip, category.equals(chip.getTag()));
        }
    }

    private void revealSheetTop() {
        if (sheet != null) {
            sheet.post(() -> {
                if (sheet != null) {
                    sheet.smoothScrollTo(0, 0);
                }
            });
        }
        if (sheetBehavior != null && sheetBehavior.getState() == BottomSheetBehavior.STATE_COLLAPSED) {
            sheetBehavior.setState(BottomSheetBehavior.STATE_HALF_EXPANDED);
        }
    }

    private void openDetails(@NonNull MapPlace p) {
        if (SmartMapData.TYPE_PLACE.equals(p.entityType) && p.json != null) {
            PlaceLinks.open(this, p.json);
        } else if (SmartMapData.TYPE_BUSINESS.equals(p.entityType)) {
            TravellerNav.push(this, BusinessDetailFragment.newInstance(p.rawId));
        }
    }

    /** Turn-by-turn guidance in a maps app, from the chosen start (or the live position). */
    private void openDirections(@NonNull MapPlace p) {
        String url = "https://www.google.com/maps/dir/?api=1&destination=" + p.lat + "," + p.lng
                + "&travelmode=" + mode.googleMapsMode();
        if (source != SRC_GPS) {
            url += "&origin=" + originLat + "," + originLng;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    /** {@code POST travel/favorites/toggle/{placeId}}; the server says the resulting state. */
    private void toggleSaved(@NonNull MapPlace p, @NonNull MaterialButton button) {
        if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
            ActionMessage.showWarning(this, getString(R.string.parity_error_login_required));
            return;
        }
        button.setEnabled(false);
        ApiClient.getApiService().toggleFavorite(p.rawId).enqueue(new Callback<ApiResponse<FavoriteToggleData>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<FavoriteToggleData>> call,
                                   @NonNull retrofit2.Response<ApiResponse<FavoriteToggleData>> response) {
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
                SavedRepository.getInstance().setSavedByDestinationId(String.valueOf(p.rawId), fav);
                SavedRepository.getInstance().fetchFavorites(requireContext(), null);
                ActionMessage.showSuccess(SmartMapFragment.this,
                        getString(fav ? R.string.ix_map_saved : R.string.ix_map_unsaved, p.name));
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

    // ------------------------------------------------------------------ rendering

    private void renderAll() {
        if (!isAdded() || controlsSection == null) {
            return;
        }
        renderStatus();
        updateFabs();
        renderControls();
        renderNotices();
        renderNav();
        renderInsight();
        renderSelected();
        renderAi();
        renderNearby();
        renderRecent();
    }

    private void renderStatus() {
        if (statusPill == null || pickBanner == null) {
            return;
        }
        String text;
        int dotColor;
        if (gpsStatus == GPS_DETECTING && source != SRC_GPS) {
            text = getString(R.string.sm_status_detecting);
            dotColor = 0xFF94A3B8;
        } else {
            text = source == SRC_GPS ? getString(R.string.sm_status_gps)
                    : source == SRC_MANUAL ? getString(R.string.sm_status_pin) : getString(R.string.sm_status_city);
            dotColor = sourceColor();
        }
        statusPill.setText(text);
        statusPill.setCompoundDrawablesRelative(dot(dotColor, 8), null, null, null);
        pickBanner.setVisibility(pickingOrigin ? View.VISIBLE : View.GONE);
    }

    private void updateFabs() {
        if (locateFab == null || pickFab == null || fitFab == null) {
            return;
        }
        boolean following = locationOverlay != null && locationOverlay.isFollowLocationEnabled();
        styleFab(locateFab, following);
        styleFab(pickFab, pickingOrigin);
        styleFab(fitFab, false);
        SmartRouting.Result eff = effectiveRoutes();
        fitFab.setVisibility(navTarget != null && eff != null && !eff.routes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void renderControls() {
        LinearLayout s = controlsSection;
        if (s == null) {
            return;
        }
        Context c = requireContext();
        s.removeAllViews();
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(row);

        TextView origin = UiKit.chip(c, getString(R.string.sm_start_from, originName()), false);
        origin.setCompoundDrawablesRelative(dot(sourceColor(), 8), null,
                icon(R.drawable.ic_chevron_down, 14, color(R.color.traveller_text_muted)), null);
        origin.setCompoundDrawablePadding(dp(6));
        origin.setOnClickListener(this::showOriginMenu);
        row.addView(origin);

        TextView radius = UiKit.chip(c, radiusLabel(radiusKm), radiusKm > 0);
        radius.setCompoundDrawablesRelative(null, null, icon(R.drawable.ic_chevron_down, 14,
                radiusKm > 0 ? Color.WHITE : color(R.color.traveller_text_muted)), null);
        radius.setCompoundDrawablePadding(dp(6));
        radius.setOnClickListener(this::showRadiusMenu);
        row.addView(radius);

        // Random: jumps to a random nearby place and reshuffles the AI picks. Icon only, so the
        // row still fits Reset on screen; the label stays for screen readers and long-press.
        TextView shuffle = UiKit.chip(c, "", false);
        shuffle.setCompoundDrawablesRelative(icon(R.drawable.ic_refresh, 16, color(R.color.traveller_text_dark)),
                null, null, null);
        shuffle.setGravity(Gravity.CENTER);
        shuffle.setPadding(dp(13), shuffle.getPaddingTop(), dp(13), shuffle.getPaddingBottom());
        shuffle.setContentDescription(getString(R.string.sm_ai_random));
        androidx.appcompat.widget.TooltipCompat.setTooltipText(shuffle, getString(R.string.sm_ai_random));
        shuffle.setOnClickListener(v -> {
            aiPicks = randomPicks();
            activeAiKey = null;
            pickRandomSpotlight(true);
            revealSheetTop();
        });
        row.addView(shuffle);

        if (hasActiveFilters()) {
            TextView reset = UiKit.chip(c, getString(R.string.sm_reset), false);
            reset.setTextColor(ROSE_TEXT);
            startIcon(reset, R.drawable.ic_msg_close, 13, ROSE_TEXT);
            reset.setOnClickListener(v -> clearFilters());
            row.addView(reset);
        }
        s.addView(scroll);

        LinearLayout info = new LinearLayout(c);
        info.setOrientation(LinearLayout.HORIZONTAL);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.setPadding(dp(2), dp(8), 0, dp(4));
        TextView count = UiKit.text(c, getString(R.string.ix_map_count, filtered.size()), 12f, R.color.traveller_text_muted, false);
        info.addView(count, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (osmLoading) {
            ProgressBar pb = new ProgressBar(c);
            pb.setIndeterminateTintList(ColorStateList.valueOf(color(R.color.traveller_text_hint)));
            info.addView(pb, new LinearLayout.LayoutParams(dp(14), dp(14)));
            TextView scanning = UiKit.text(c, " " + getString(R.string.sm_scanning), 11f, R.color.traveller_text_hint, false);
            info.addView(scanning);
        }
        s.addView(info);
    }

    private void renderNotices() {
        LinearLayout s = noticeSection;
        if (s == null) {
            return;
        }
        s.removeAllViews();
        if (source != SRC_GPS && dismissedGpsNotice != gpsStatus) {
            if (gpsStatus == GPS_DENIED) {
                s.addView(banner(AMBER_BG, AMBER_TEXT, getString(R.string.sm_gps_denied),
                        getString(R.string.sm_gps_allow), () -> requestLocation(true)));
            } else if (gpsStatus == GPS_OFF) {
                s.addView(banner(AMBER_BG, AMBER_TEXT, getString(R.string.sm_gps_off),
                        getString(R.string.sm_gps_turn_on), this::openLocationSettings));
            } else if (gpsStatus == GPS_SLOW) {
                s.addView(banner(AMBER_BG, AMBER_TEXT, getString(R.string.sm_gps_timeout), null, null));
            } else if (gpsStatus == GPS_READY && lastFix != null && autoGps
                    && !inServiceArea(lastFix.getLatitude(), lastFix.getLongitude())) {
                s.addView(banner(AMBER_BG, AMBER_TEXT, getString(R.string.sm_gps_outside, originName()), null, null));
            }
        }
        if (catalogError != null) {
            s.addView(banner(ROSE_BG, ROSE_TEXT, catalogError, getString(R.string.sm_retry), this::loadCatalog));
        }
    }

    private View banner(int bg, int fg, String text, @Nullable String action, @Nullable Runnable onAction) {
        Context c = requireContext();
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(rounded(bg, 12));
        b.setPadding(dp(12), dp(10), dp(6), dp(10));
        TextView t = UiKit.text(c, text, 12.5f, R.color.traveller_text_dark, false);
        t.setTextColor(fg);
        b.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (action != null && onAction != null) {
            TextView a = UiKit.text(c, action, 12.5f, R.color.traveller_text_dark, true);
            a.setTextColor(fg);
            a.setPadding(dp(10), dp(6), dp(8), dp(6));
            a.setOnClickListener(v -> onAction.run());
            b.addView(a);
        } else {
            ImageView close = closeButton(c, v -> {
                dismissedGpsNotice = gpsStatus;
                renderNotices();
            });
            b.addView(close);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private void renderNav() {
        LinearLayout s = navSection;
        if (s == null) {
            return;
        }
        s.removeAllViews();
        updateFabs();
        if (navTarget == null) {
            return;
        }
        Context c = requireContext();
        LinearLayout card = box(c);
        card.setBackground(stroked(color(R.color.traveller_card_bg), color(R.color.traveller_navy), 16));

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView kicker = UiKit.text(c, getString(R.string.sm_nav_title).toUpperCase(Locale.getDefault()), 11f,
                R.color.traveller_navy, true);
        kicker.setLetterSpacing(0.06f);
        titles.addView(kicker);
        TextView to = UiKit.text(c, getString(R.string.sm_nav_to, navTarget.name), 15.5f, R.color.traveller_text_dark, true);
        to.setMaxLines(2);
        to.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(to);
        head.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(closeButton(c, v -> stopNavigation()));
        card.addView(head);

        // Four ways to travel.
        LinearLayout modes = new LinearLayout(c);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        modes.setPadding(0, dp(12), 0, 0);
        for (SmartRouting.Mode m : SmartRouting.Mode.values()) {
            boolean active = m == mode;
            TextView t = UiKit.text(c, modeLabel(m), 12f, R.color.traveller_text_dark, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(4), dp(9), dp(4), dp(8));
            int fg = active ? Color.WHITE : color(R.color.traveller_text_dark);
            t.setTextColor(fg);
            t.setCompoundDrawablesRelative(null, icon(modeIcon(m), 22, fg), null, null);
            t.setCompoundDrawablePadding(dp(4));
            t.setBackground(active ? rounded(color(R.color.traveller_navy), 12)
                    : stroked(color(R.color.app_surface_subtle), color(R.color.app_border), 12));
            t.setOnClickListener(v -> setMode(m));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(m == SmartRouting.Mode.CAR ? 0 : dp(6));
            modes.addView(t, lp);
        }
        card.addView(modes);

        if (mode.allowsCustomSpeed()) {
            card.addView(speedControl(c));
        }

        SmartRouting.Result eff = effectiveRoutes();
        if (routing && eff == null) {
            LinearLayout loading = new LinearLayout(c);
            loading.setGravity(Gravity.CENTER);
            loading.setPadding(0, dp(16), 0, dp(10));
            ProgressBar pb = new ProgressBar(c);
            pb.setIndeterminateTintList(ColorStateList.valueOf(color(R.color.traveller_navy)));
            loading.addView(pb, new LinearLayout.LayoutParams(dp(18), dp(18)));
            loading.addView(UiKit.text(c, "  " + getString(R.string.sm_routing), 12.5f, R.color.traveller_text_muted, false));
            card.addView(loading);
        } else if (eff != null) {
            SmartRouting.Route active = eff.byId(selectedRouteId);
            if (active != null) {
                LinearLayout grid = new LinearLayout(c);
                grid.setOrientation(LinearLayout.HORIZONTAL);
                grid.setBackground(stroked(color(R.color.app_surface_subtle), color(R.color.app_border), 12));
                grid.setPadding(dp(12), dp(10), dp(12), dp(10));
                grid.addView(stat(c, getString(R.string.sm_distance), SmartMapData.formatDistance(active.distanceKm),
                        color(R.color.traveller_text_dark)), weight1());
                grid.addView(stat(c, getString(R.string.sm_travel_time), duration(active.durationSeconds),
                        color(R.color.traveller_navy)), weight1());
                grid.addView(stat(c, getString(R.string.sm_arrival), arrival(active.durationSeconds), GREEN), weight1());
                LinearLayout.LayoutParams glp = matchWrap(dp(12));
                card.addView(grid, glp);
            }
            String notice = noticeText(eff);
            if (notice != null) {
                TextView n = UiKit.text(c, notice, 11.5f, R.color.traveller_text_dark, false);
                n.setTextColor(AMBER_TEXT);
                startIcon(n, R.drawable.ic_msg_info, 15, AMBER_TEXT);
                n.setBackground(rounded(AMBER_BG, 10));
                n.setPadding(dp(10), dp(8), dp(10), dp(8));
                card.addView(n, matchWrap(dp(8)));
            }
            TextView optionsTitle = UiKit.text(c, getString(R.string.sm_route_options, eff.routes.size())
                    .toUpperCase(Locale.getDefault()), 11f, R.color.traveller_text_muted, true);
            optionsTitle.setPadding(0, dp(12), 0, dp(2));
            card.addView(optionsTitle);
            for (SmartRouting.Route r : eff.routes) {
                card.addView(routeRow(c, r, r == active));
            }
            if (routing) {
                card.addView(UiKit.caption(c, getString(R.string.sm_routing)));
            }
        }

        if (source == SRC_GPS) {
            TextView live = UiKit.text(c, getString(R.string.sm_live_tracking), 11.5f, R.color.traveller_text_muted, false);
            live.setCompoundDrawablesRelative(dot(0xFF10B981, 8), null, null, null);
            live.setCompoundDrawablePadding(dp(6));
            card.addView(live, matchWrap(dp(10)));
        }

        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton fit = UiKit.button(c, getString(R.string.sm_fit_route), false);
        fit.setOnClickListener(v -> fitRoute());
        MaterialButton go = UiKit.button(c, getString(R.string.sm_open_maps), true);
        MapPlace target = navTarget;
        go.setOnClickListener(v -> openDirections(target));
        actions.addView(fit, weighted(true));
        actions.addView(go, weighted(false));
        card.addView(actions);
        s.addView(card);
    }

    private View speedControl(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(stroked(color(R.color.app_surface_subtle), color(R.color.app_border), 12));
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setLayoutParams(matchWrap(dp(10)));

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.addView(UiKit.text(c, getString(R.string.sm_speed_title), 12.5f, R.color.traveller_text_dark, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView value = UiKit.text(c, speedLabel(customSpeed), 12.5f, R.color.traveller_navy, true);
        top.addView(value);
        box.addView(top);

        SeekBar bar = new SeekBar(c);
        bar.setMax(120);
        bar.setProgress(customSpeed);
        bar.setProgressTintList(ColorStateList.valueOf(color(R.color.traveller_navy)));
        bar.setThumbTintList(ColorStateList.valueOf(color(R.color.traveller_navy)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    customSpeed = progress;
                    value.setText(speedLabel(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                drawRoutes();
                renderNav();
            }
        });
        box.addView(bar, matchWrap(dp(6)));

        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout presets = new LinearLayout(c);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        presets.setPadding(0, dp(6), 0, 0);
        for (int v : new int[]{0, 15, 30, 45, 60, 80, 100, 120}) {
            TextView chip = UiKit.chip(c, v == 0 ? getString(R.string.sm_speed_auto) : String.valueOf(v), v == customSpeed);
            chip.setTextSize(11.5f);
            chip.setPadding(dp(10), dp(5), dp(10), dp(5));
            chip.setOnClickListener(x -> {
                customSpeed = v;
                drawRoutes();
                renderNav();
            });
            presets.addView(chip);
        }
        scroll.addView(presets);
        box.addView(scroll);
        return box;
    }

    private String speedLabel(int speed) {
        return speed == 0 ? getString(R.string.sm_speed_auto) : getString(R.string.sm_speed_value, speed);
    }

    private View routeRow(Context c, SmartRouting.Route r, boolean active) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(active ? stroked(BLUE_BG, color(R.color.traveller_navy), 12)
                : stroked(color(R.color.traveller_card_bg), color(R.color.app_border), 12));
        LinearLayout left = new LinearLayout(c);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout labelRow = new LinearLayout(c);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        labelRow.addView(UiKit.text(c, routeLabel(r), 13f, R.color.traveller_text_dark, true));
        if (r.estimated) {
            TextView est = UiKit.text(c, getString(R.string.sm_estimated), 10f, R.color.traveller_text_dark, true);
            est.setTextColor(AMBER_TEXT);
            est.setBackground(rounded(AMBER_BG, 8));
            est.setPadding(dp(6), dp(2), dp(6), dp(2));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.setMarginStart(dp(6));
            labelRow.addView(est, elp);
        }
        left.addView(labelRow);
        TextView via = UiKit.text(c, r.summary.isEmpty() ? providerLabel(r.provider) : getString(R.string.sm_via, r.summary),
                11.5f, R.color.traveller_text_muted, false);
        via.setSingleLine(true);
        via.setEllipsize(TextUtils.TruncateAt.END);
        left.addView(via);
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);
        right.addView(UiKit.text(c, duration(r.durationSeconds), 13f, R.color.traveller_navy, true));
        right.addView(UiKit.text(c, SmartMapData.formatDistance(r.distanceKm), 11.5f, R.color.traveller_text_muted, false));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.setMarginStart(dp(8));
        row.addView(right, rlp);
        row.setOnClickListener(v -> {
            selectedRouteId = r.id;
            drawRoutes();
            renderNav();
        });
        row.setLayoutParams(matchWrap(dp(6)));
        return row;
    }

    private void renderInsight() {
        LinearLayout s = insightSection;
        if (s == null) {
            return;
        }
        s.removeAllViews();
        if (insight == null) {
            return;
        }
        Context c = requireContext();
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setBackground(rounded(BLUE_BG, 12));
        b.setPadding(dp(12), dp(10), dp(6), dp(10));
        ImageView spark = new ImageView(c);
        spark.setImageResource(R.drawable.ic_ai_sparkle);
        spark.setImageTintList(ColorStateList.valueOf(color(R.color.traveller_navy)));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(16), dp(16));
        ilp.setMarginEnd(dp(8));
        ilp.topMargin = dp(2);
        b.addView(spark, ilp);
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(UiKit.text(c, insight[0], 13f, R.color.traveller_text_dark, true));
        TextView sum = UiKit.text(c, insight[1], 12f, R.color.traveller_text_muted, false);
        sum.setPadding(0, dp(2), 0, 0);
        texts.addView(sum);
        if (insight.length > 2 && !insight[2].isEmpty()) {
            TextView stars = ratingView(c, insight[2], 12f, R.color.traveller_text_muted);
            stars.setPadding(0, dp(3), 0, 0);
            texts.addView(stars);
        }
        b.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        b.addView(closeButton(c, v -> {
            insight = null;
            activeAiKey = null;
            renderAll();
        }));
        b.setLayoutParams(matchWrap(dp(4)));
        s.addView(b);
    }

    private void renderSelected() {
        LinearLayout s = selectedSection;
        if (s == null) {
            return;
        }
        s.removeAllViews();
        MapPlace p = selected;
        if (p == null) {
            return;
        }
        Context c = requireContext();
        LinearLayout card = box(c);

        if (SmartMapData.SOURCE_CATALOG.equals(p.source)) {
            FrameLayout media = new FrameLayout(c);
            ImageView img = new ImageView(c);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackgroundResource(R.drawable.bg_shimmer_image_placeholder);
            img.setClipToOutline(true);
            img.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(14));
                }
            });
            UiKit.loadImage(img, p.imageUrl.isEmpty() ? null : p.imageUrl);
            media.addView(img, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)));
            TextView badge = UiKit.text(c, categoryLabel(p), 10.5f, R.color.traveller_text_dark, true);
            badge.setTextColor(Color.WHITE);
            badge.setBackground(rounded(color(R.color.traveller_navy), 12));
            badge.setPadding(dp(10), dp(4), dp(10), dp(4));
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
            blp.setMargins(dp(10), dp(10), 0, 0);
            media.addView(badge, blp);
            if (p.rating > 0) {
                TextView rating = ratingView(c, ratingText(p.rating), 12f, R.color.traveller_text_dark);
                rating.setTextColor(0xFFFCD34D);
                rating.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                rating.setBackground(rounded(0x99000000, 8));
                rating.setPadding(dp(8), dp(3), dp(8), dp(3));
                FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
                rlp.setMargins(dp(10), 0, 0, dp(10));
                media.addView(rating, rlp);
            }
            LinearLayout.LayoutParams mlp = matchWrap(0);
            mlp.bottomMargin = dp(10);
            card.addView(media, mlp);
        }

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.TOP);
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        if (!SmartMapData.SOURCE_CATALOG.equals(p.source)) {
            TextView cat = UiKit.text(c, categoryLabel(p).toUpperCase(Locale.getDefault()), 10.5f, R.color.traveller_navy, true);
            cat.setTextColor(kindColor(p.categoryKey));
            texts.addView(cat);
        }
        texts.addView(UiKit.text(c, p.name, 16f, R.color.traveller_text_dark, true));
        if (!p.address.isEmpty()) {
            TextView addr = UiKit.text(c, p.address, 12f, R.color.traveller_text_muted, false);
            addr.setPadding(0, dp(3), 0, 0);
            startIcon(addr, R.drawable.ic_location_pin, 14, color(R.color.traveller_navy));
            texts.addView(addr);
        }
        head.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);
        right.addView(closeButton(c, v -> {
            selected = null;
            refreshMarkers();
            renderAll();
        }));
        TextView dist = UiKit.text(c, SmartMapData.formatDistance(distanceTo(p)), 12.5f, R.color.traveller_text_dark, true);
        dist.setTextColor(GREEN);
        dist.setSingleLine(true);
        right.addView(dist, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        rightLp.setMarginStart(dp(8));
        head.addView(right, rightLp);
        card.addView(head);

        String description = p.description.isEmpty() && SmartMapData.SOURCE_OSM.equals(p.source)
                ? getString(R.string.sm_osm_found, categoryLabel(p)) : p.description;
        if (!description.isEmpty()) {
            TextView desc = UiKit.text(c, description, 12.5f, R.color.traveller_text_muted, false);
            desc.setMaxLines(3);
            desc.setEllipsize(TextUtils.TruncateAt.END);
            desc.setLineSpacing(dp(2), 1f);
            card.addView(desc, matchWrap(dp(8)));
        }

        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setBaselineAligned(false);
        MaterialButton nav = actionButton(c, getString(R.string.sm_navigate_here), true);
        nav.setOnClickListener(v -> startNavigation(p));
        boolean details = p.hasDetails() && (p.json != null || SmartMapData.TYPE_BUSINESS.equals(p.entityType));
        boolean save = SmartMapData.TYPE_PLACE.equals(p.entityType);
        // Navigate has the longest label, so it gets a wider share of a three-button row.
        LinearLayout.LayoutParams navLp = weighted(details || save);
        navLp.weight = details && save ? 1.4f : 1f;
        actions.addView(nav, navLp);
        if (details) {
            MaterialButton d = actionButton(c, getString(R.string.ix_map_details), false);
            d.setOnClickListener(v -> openDetails(p));
            actions.addView(d, weighted(save));
        }
        if (save) {
            MaterialButton sv = actionButton(c, getString(R.string.ix_map_save), false);
            sv.setOnClickListener(v -> toggleSaved(p, sv));
            actions.addView(sv, weighted(false));
        }
        card.addView(actions);
        s.addView(card);
    }

    private void renderAi() {
        LinearLayout s = aiSection;
        if (s == null) {
            return;
        }
        s.removeAllViews();
        Context c = requireContext();
        TextView title = UiKit.text(c, getString(R.string.sm_ai_picks), 13f, R.color.traveller_text_dark, true);
        startIcon(title, R.drawable.ic_ai_sparkle, 15, 0xFFF59E0B);
        title.setPadding(dp(2), dp(10), 0, dp(6));
        s.addView(title);
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (AiPick rec : aiPicks) {
            TextView chip = UiKit.chip(c, getString(rec.label), rec.key.equals(activeAiKey));
            chip.setTextSize(12f);
            chip.setOnClickListener(v -> onAiPick(rec));
            row.addView(chip);
        }
        scroll.addView(row);
        s.addView(scroll);
    }

    private void renderNearby() {
        LinearLayout s = nearbySection;
        if (s == null) {
            return;
        }
        s.removeAllViews();
        Context c = requireContext();
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(2), dp(16), 0, dp(4));
        head.addView(UiKit.text(c, getString(R.string.sm_nearby_title, filtered.size()), 15f, R.color.traveller_text_dark, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(UiKit.text(c, getString(R.string.sm_sorted), 11.5f, R.color.traveller_text_hint, false));
        s.addView(head);

        if (catalogLoading && filtered.isEmpty()) {
            TextView loading = UiKit.body(c, getString(R.string.sm_loading));
            loading.setPadding(0, dp(12), 0, dp(12));
            s.addView(loading);
            return;
        }
        if (filtered.isEmpty()) {
            LinearLayout empty = new LinearLayout(c);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(0, dp(14), 0, dp(6));
            TextView t = UiKit.text(c, getString(R.string.sm_empty_title), 14f, R.color.traveller_text_dark, true);
            t.setGravity(Gravity.CENTER);
            empty.addView(t);
            TextView b = UiKit.body(c, getString(R.string.sm_empty_body));
            b.setGravity(Gravity.CENTER);
            empty.addView(b);
            if (hasActiveFilters()) {
                MaterialButton reset = UiKit.button(c, getString(R.string.sm_reset_filters), true);
                reset.setOnClickListener(v -> clearFilters());
                empty.addView(reset);
            }
            s.addView(empty);
            return;
        }
        int n = Math.min(nearbyShown, filtered.size());
        for (int i = 0; i < n; i++) {
            Ranked r = filtered.get(i);
            s.addView(placeRow(c, r.place, r.distanceKm, null, getString(R.string.sm_go),
                    () -> startNavigation(r.place), () -> selectPlace(r.place, true)));
        }
        if (filtered.size() > n) {
            MaterialButton more = UiKit.button(c, getString(R.string.sm_show_more), false);
            more.setOnClickListener(v -> {
                nearbyShown += NEARBY_PAGE;
                renderNearby();
            });
            s.addView(more);
        }
    }

    private void renderRecent() {
        LinearLayout s = recentSection;
        if (s == null || store == null) {
            return;
        }
        s.removeAllViews();
        Context c = requireContext();
        long left = store.restoreMillisLeft(System.currentTimeMillis());
        int seconds = (int) Math.max(1, (left + 999) / 1000);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(2), dp(20), 0, dp(4));
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView kicker = UiKit.text(c, getString(R.string.sm_history).toUpperCase(Locale.getDefault()), 10.5f,
                R.color.traveller_navy, true);
        startIcon(kicker, R.drawable.ic_biz_clock, 12, color(R.color.traveller_navy));
        titles.addView(kicker);
        titles.addView(UiKit.text(c, getString(R.string.sm_recent_title), 15f, R.color.traveller_text_dark, true));
        head.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (left > 0) {
            TextView restore = UiKit.chip(c, getString(R.string.sm_recent_restore, seconds), false);
            restore.setTextSize(12f);
            startIcon(restore, R.drawable.ic_chat_reset, 14, color(R.color.traveller_navy));
            restore.setOnClickListener(v -> {
                recent = store.restore(System.currentTimeMillis());
                main.removeCallbacks(restoreTick);
                renderRecent();
            });
            head.addView(restore);
        }
        if (!recent.isEmpty()) {
            TextView clear = UiKit.chip(c, getString(R.string.sm_recent_clear), false);
            clear.setTextSize(12f);
            clear.setTextColor(ROSE_TEXT);
            startIcon(clear, R.drawable.ic_chat_trash, 14, ROSE_TEXT);
            clear.setOnClickListener(v -> {
                store.clear(System.currentTimeMillis());
                recent = new ArrayList<>();
                main.removeCallbacks(restoreTick);
                main.post(restoreTick);
            });
            head.addView(clear);
        }
        s.addView(head);

        if (recent.isEmpty()) {
            TextView empty = UiKit.body(c, left > 0 ? getString(R.string.sm_recent_cleared, seconds)
                    : getString(R.string.sm_recent_empty));
            empty.setPadding(0, dp(6), 0, dp(6));
            s.addView(empty);
            return;
        }
        for (RecentPlacesStore.Entry e : recent) {
            MapPlace p = e.place;
            String badge = getString(RecentPlacesStore.NAVIGATED.equals(e.actionType)
                    ? R.string.sm_recent_navigated : R.string.sm_recent_viewed);
            s.addView(placeRow(c, p, distanceTo(p), badge, getString(R.string.sm_navigate),
                    () -> startNavigation(p), () -> selectPlace(p, true)));
        }
    }

    /** Thumbnail, category and distance, name, address and rating, with one action button. */
    private View placeRow(Context c, MapPlace p, double km, @Nullable String badge, String actionLabel,
                          Runnable action, Runnable open) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(10), dp(8), dp(10));
        boolean isSelected = selected != null && selected.id.equals(p.id);
        row.setBackground(isSelected ? rounded(BLUE_BG, 12) : null);
        row.addView(thumb(c, p));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView cat = UiKit.text(c, categoryLabel(p).toUpperCase(Locale.getDefault()), 10f, R.color.traveller_navy, true);
        cat.setTextColor(kindColor(p.categoryKey));
        cat.setSingleLine(true);
        cat.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(cat, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView dist = UiKit.text(c, SmartMapData.formatDistance(km), 12f, R.color.traveller_text_dark, true);
        dist.setTextColor(GREEN);
        top.addView(dist);
        texts.addView(top);
        TextView name = UiKit.text(c, p.name, 14f, R.color.traveller_text_dark, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(name);
        List<String> meta = new ArrayList<>();
        if (badge != null) {
            meta.add(badge);
        }
        if (!p.address.isEmpty()) {
            meta.add(p.address);
        }
        if (!meta.isEmpty() || p.rating > 0) {
            LinearLayout subRow = new LinearLayout(c);
            subRow.setOrientation(LinearLayout.HORIZONTAL);
            subRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView sub = UiKit.text(c, SmartMapData.join(" · ", meta), 11.5f, R.color.traveller_text_muted, false);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            subRow.addView(sub, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (p.rating > 0) {
                TextView stars = ratingView(c, ratingText(p.rating), 11.5f, R.color.traveller_text_muted);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                slp.setMarginStart(dp(6));
                subRow.addView(stars, slp);
            }
            texts.addView(subRow);
        }
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(10));
        tlp.setMarginEnd(dp(8));
        row.addView(texts, tlp);

        TextView go = UiKit.text(c, actionLabel, 12f, R.color.traveller_text_dark, true);
        go.setTextColor(Color.WHITE);
        go.setBackground(rounded(color(R.color.traveller_navy), 10));
        go.setPadding(dp(12), dp(8), dp(12), dp(8));
        go.setOnClickListener(v -> action.run());
        row.addView(go);

        row.setOnClickListener(v -> open.run());
        row.setContentDescription(p.name);
        return row;
    }

    private View thumb(Context c, MapPlace p) {
        int size = dp(52);
        if (SmartMapData.SOURCE_CATALOG.equals(p.source) && !p.imageUrl.isEmpty()) {
            ImageView img = new ImageView(c);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackgroundResource(R.drawable.bg_shimmer_image_placeholder);
            img.setClipToOutline(true);
            img.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(10));
                }
            });
            UiKit.loadImage(img, p.imageUrl);
            img.setLayoutParams(new LinearLayout.LayoutParams(size, size));
            return img;
        }
        FrameLayout box = new FrameLayout(c);
        int tint = kindColor(p.categoryKey);
        box.setBackground(rounded((tint & 0x00FFFFFF) | 0x22000000, 10));
        ImageView icon = new ImageView(c);
        icon.setImageResource(R.drawable.ic_location_pin);
        icon.setImageTintList(ColorStateList.valueOf(tint));
        box.addView(icon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        box.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return box;
    }

    // ------------------------------------------------------------------ text

    @StringRes
    private static int categoryChipLabel(String key) {
        switch (key) {
            case SmartMapData.CAT_CAFE: return R.string.sm_cat_cafe;
            case SmartMapData.CAT_RESTAURANT: return R.string.sm_cat_restaurant;
            case SmartMapData.CAT_HOTEL: return R.string.sm_cat_hotel;
            case SmartMapData.CAT_TEMPLE: return R.string.sm_cat_temple;
            case SmartMapData.CAT_ATTRACTION: return R.string.sm_cat_attraction;
            case SmartMapData.CAT_PARK: return R.string.sm_cat_park;
            default: return R.string.sm_cat_all;
        }
    }

    /** The catalog's own category name, else a label for the category. */
    private String categoryLabel(@NonNull MapPlace p) {
        if (!p.categoryLabel.trim().isEmpty()) {
            return p.categoryLabel.trim();
        }
        switch (p.categoryKey) {
            case SmartMapData.CAT_CAFE: return getString(R.string.sm_label_cafe);
            case SmartMapData.CAT_RESTAURANT: return getString(R.string.sm_label_restaurant);
            case SmartMapData.CAT_HOTEL: return getString(R.string.sm_label_hotel);
            case SmartMapData.CAT_TEMPLE: return getString(R.string.sm_label_temple);
            case SmartMapData.CAT_PARK: return getString(R.string.sm_label_park);
            default: return getString(R.string.sm_label_attraction);
        }
    }

    private String modeLabel(SmartRouting.Mode m) {
        switch (m) {
            case WALKING: return getString(R.string.ix_mode_walk);
            case BICYCLE: return getString(R.string.ix_mode_bicycle);
            case MOTORCYCLE: return getString(R.string.ix_mode_motorcycle);
            default: return getString(R.string.ix_mode_car);
        }
    }

    @DrawableRes
    private static int modeIcon(SmartRouting.Mode m) {
        switch (m) {
            case WALKING: return R.drawable.ic_mode_walk;
            case BICYCLE: return R.drawable.ic_mode_bicycle;
            case MOTORCYCLE: return R.drawable.ic_mode_motorbike;
            default: return R.drawable.ic_mode_car;
        }
    }

    private String routeLabel(SmartRouting.Route r) {
        if (r.provider == SmartRouting.Provider.OFFLINE) return getString(R.string.sm_route_direct);
        if (r.fastest && r.shortest) return getString(R.string.sm_route_fastest_shortest);
        if (r.fastest) return getString(R.string.sm_route_fastest);
        if (r.shortest) return getString(R.string.sm_route_shortest);
        return getString(R.string.sm_route_alt, r.alternativeNumber);
    }

    private String providerLabel(SmartRouting.Provider p) {
        switch (p) {
            case FOOT: return getString(R.string.sm_provider_foot);
            case BIKE: return getString(R.string.sm_provider_bike);
            case ROAD_ESTIMATED: return getString(R.string.sm_provider_road_est);
            case OFFLINE: return getString(R.string.sm_provider_offline);
            default: return getString(R.string.sm_provider_road);
        }
    }

    @Nullable
    private String noticeText(SmartRouting.Result r) {
        switch (r.notice) {
            case MOTORCYCLE_ESTIMATE: return getString(R.string.sm_notice_moto);
            case MODE_SERVER_BUSY: return getString(R.string.sm_notice_busy, modeLabel(r.mode).toLowerCase(Locale.getDefault()));
            case OFFLINE: return getString(R.string.sm_notice_offline);
            case CUSTOM_SPEED: return getString(R.string.sm_notice_speed, r.customSpeedKmh);
            default: return null;
        }
    }

    private String duration(long seconds) {
        int minutes = (int) Math.max(1, Math.round(seconds / 60.0));
        return TravelEstimates.formatDuration(minutes, getString(R.string.ix_unit_min), getString(R.string.ix_unit_hour));
    }

    private String arrival(long seconds) {
        return DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                .format(new Date(System.currentTimeMillis() + Math.max(60, seconds) * 1000L));
    }

    private String getStringSafe(@StringRes int res) {
        Context c = getContext();
        return c != null ? c.getString(res) : "";
    }

    // ------------------------------------------------------------------ small views

    private LinearLayout box(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(stroked(color(R.color.traveller_card_bg), color(R.color.app_border), 16));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = matchWrap(dp(8));
        lp.bottomMargin = dp(4);
        card.setLayoutParams(lp);
        return card;
    }

    private View stat(Context c, String label, String value, @ColorInt int valueColor) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiKit.text(c, label.toUpperCase(Locale.getDefault()), 10f, R.color.traveller_text_hint, true));
        TextView v = UiKit.text(c, value, 14f, R.color.traveller_text_dark, true);
        v.setTextColor(valueColor);
        col.addView(v);
        return col;
    }

    private ImageView closeButton(Context c, View.OnClickListener click) {
        ImageView close = new ImageView(c);
        close.setImageResource(R.drawable.ic_msg_close);
        close.setImageTintList(ColorStateList.valueOf(color(R.color.traveller_text_muted)));
        int pad = dp(7);
        close.setPadding(pad, pad, pad, pad);
        close.setContentDescription(getString(R.string.sm_close));
        close.setOnClickListener(click);
        close.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        return close;
    }

    /** A vector icon tinted and sized for a TextView's compound drawable. */
    @Nullable
    private Drawable icon(@DrawableRes int res, float sizeDp, @ColorInt int tint) {
        Drawable d = ContextCompat.getDrawable(requireContext(), res);
        if (d == null) {
            return null;
        }
        d = DrawableCompat.wrap(d.mutate());
        DrawableCompat.setTint(d, tint);
        int size = dp(sizeDp);
        d.setBounds(0, 0, size, size);
        return d;
    }

    private void startIcon(@NonNull TextView tv, @DrawableRes int res, float sizeDp, @ColorInt int tint) {
        tv.setCompoundDrawablesRelative(icon(res, sizeDp, tint), null, null, null);
        tv.setCompoundDrawablePadding(dp(6));
        tv.setGravity(tv.getGravity() | Gravity.CENTER_VERTICAL);
    }

    /** "4.3" after a star icon. */
    private TextView ratingView(Context c, String rating, float sizeSp, int colorRes) {
        TextView tv = UiKit.text(c, rating, sizeSp, colorRes, false);
        Drawable star = ContextCompat.getDrawable(c, R.drawable.ic_star);
        if (star != null) {
            int size = dp(sizeSp + 2);
            star.setBounds(0, 0, size, size);
            tv.setCompoundDrawablesRelative(star, null, null, null);
            tv.setCompoundDrawablePadding(dp(3));
        }
        tv.setGravity(Gravity.CENTER_VERTICAL);
        return tv;
    }

    private Drawable dot(@ColorInt int colour, int sizeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(colour);
        d.setBounds(0, 0, dp(sizeDp), dp(sizeDp));
        return d;
    }

    private GradientDrawable rounded(@ColorInt int fill, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private GradientDrawable stroked(@ColorInt int fill, @ColorInt int stroke, float radiusDp) {
        GradientDrawable d = rounded(fill, radiusDp);
        d.setStroke(dp(1), stroke);
        return d;
    }

    private LinearLayout.LayoutParams matchWrap(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        return lp;
    }

    private static LinearLayout.LayoutParams weight1() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    /** Card action button: one line with tighter padding, so labels fit three to a row. */
    private MaterialButton actionButton(Context c, String text, boolean primary) {
        MaterialButton b = UiKit.button(c, text, primary);
        b.setMaxLines(1);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setPadding(dp(8), b.getPaddingTop(), dp(8), b.getPaddingBottom());
        return b;
    }

    private LinearLayout.LayoutParams weighted(boolean gapAfter) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.topMargin = dp(12);
        if (gapAfter) {
            lp.setMarginEnd(dp(8));
        }
        return lp;
    }

    private void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        }
        v.clearFocus();
    }

    private int dp(float value) {
        return UiKit.dp(requireContext(), value);
    }

    @ColorInt
    private int color(int res) {
        return ContextCompat.getColor(requireContext(), res);
    }

    // ------------------------------------------------------------------ static helpers

    /** Shared client for Overpass and OSRM, naming the app as their usage policies ask. */
    @NonNull
    private static OkHttpClient http(@NonNull Context c) {
        OkHttpClient client = http;
        if (client == null) {
            synchronized (SmartMapFragment.class) {
                client = http;
                if (client == null) {
                    final String agent = userAgent(c.getApplicationContext());
                    client = new OkHttpClient.Builder()
                            .connectTimeout(8, TimeUnit.SECONDS)
                            .readTimeout(10, TimeUnit.SECONDS)
                            .callTimeout(12, TimeUnit.SECONDS)
                            .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                                    .header("User-Agent", agent).build()))
                            .build();
                    http = client;
                }
            }
        }
        return client;
    }

    /**
     * "SmartTourismApp/1.0 (Android)". OpenStreetMap refuses tiles to generic or template user
     * agents such as osmdroid's default or a com.example package name.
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

    /** Cambodia's bounding box with about 50 km of margin for border towns. */
    @VisibleForTesting
    static boolean inServiceArea(double lat, double lng) {
        return lat >= 9.4 && lat <= 15.1 && lng >= 101.8 && lng <= 108.1;
    }
}
