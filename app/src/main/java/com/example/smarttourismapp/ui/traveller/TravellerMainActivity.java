package com.example.smarttourismapp.ui.traveller;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.smarttourismapp.ui.traveller.base.ScrollMemory;
import com.example.smarttourismapp.ui.traveller.map.SmartMapFragment;
import com.example.smarttourismapp.ui.traveller.discover.DiscoverListFragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.RealtimeProfileManager;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.common.network.NetworkStatusBannerHelper;
import com.example.smarttourismapp.utils.AppLock;

public class TravellerMainActivity extends AppCompatActivity {

    private static final String STATE_ACTIVE_TAB = "state_active_tab";
    private static final String STATE_PREVIOUS_TAB = "state_previous_tab";

    private static final int TAB_HOME = 0;
    private static final int TAB_EXPLORE = 1;
    private static final int TAB_MAP = 2;
    private static final int TAB_EVENTS = 3;
    private static final int TAB_PROFILE = 4;
    /** Full-screen AI chat: opened from Home (no bar item); Back returns to the previous tab. */
    private static final int TAB_CHAT = 5;

    private View rootMain;
    private View navHostFragment;
    private LinearLayout bottomNavBar;
    private ImageView ivNavHome, ivNavExplore, ivNavMap, ivNavEvents, ivNavProfile;
    private TextView tvNavHome, tvNavExplore, tvNavMap, tvNavEvents, tvNavProfile;

    private Fragment homeFragment;
    private Fragment exploreFragment;
    private Fragment chatFragment;
    private Fragment mapFragment;
    private Fragment eventsFragment;
    private Fragment profileFragment;

    /** Floating AI chat button shown over every traveller screen except the chat. */
    @Nullable
    private View fabAiChat;
    private boolean imeVisible;
    /** True while the button is tucked away because the user is scrolling. */
    private boolean aiChatHiddenForScroll;
    /** Scroll events right after a screen change are scroll restoration, not the user. */
    private long aiChatScrollIgnoreUntilMs;
    private final Runnable showAiChatAfterScroll = () -> setAiChatScrollHidden(false);

    private int activeTab = TAB_HOME;
    private int previousTab = TAB_HOME;

    /** App lock: the phone's screen-lock prompt; leaving it without unlocking closes the app. */
    private final ActivityResultLauncher<Intent> unlockLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    AppLock.markUnlocked();
                } else {
                    AppLock.markLocked();
                    finish();
                }
            });

    private ScrollMemory scrollMemory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int screenBg = ContextCompat.getColor(this, R.color.traveller_screen_bg);
        int navyColor = ContextCompat.getColor(this, R.color.traveller_navy);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.auto(screenBg, screenBg),
                SystemBarStyle.dark(navyColor)
        );
        setContentView(R.layout.activity_traveller_main);
        // Back returns every screen to where it was scrolled, even after it reloads its content.
        scrollMemory = ScrollMemory.install(this, R.id.navHostFragment);

        rootMain = findViewById(R.id.main);
        navHostFragment = findViewById(R.id.navHostFragment);
        bottomNavBar = findViewById(R.id.bottomNavBar);
        ViewCompat.setOnApplyWindowInsetsListener(rootMain, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            updateAiChatButton();
            boolean isChatFullscreen = activeTab == TAB_CHAT
                    && getSupportFragmentManager().getBackStackEntryCount() == 0;
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right,
                    isChatFullscreen ? bottomInset : 0);

            int navBottomPadding = 0;
            if (bottomNavBar != null) {
                int baseBottom = Math.round(10 * getResources().getDisplayMetrics().density);
                navBottomPadding = baseBottom + systemBars.bottom;
                bottomNavBar.setPadding(
                        bottomNavBar.getPaddingLeft(),
                        bottomNavBar.getPaddingTop(),
                        bottomNavBar.getPaddingRight(),
                        navBottomPadding
                );
            }

            if (navHostFragment != null) {
                if (isChatFullscreen) {
                    navHostFragment.setPadding(0, 0, 0, 0);
                } else {
                    int navHeight = (bottomNavBar != null && bottomNavBar.getHeight() > 0)
                            ? bottomNavBar.getHeight()
                            : Math.round(56 * getResources().getDisplayMetrics().density) + navBottomPadding;
                    int hostImePadding = Math.max(0, ime.bottom - navHeight);
                    navHostFragment.setPadding(0, 0, 0, hostImePadding);
                }
            }
            return insets;
        });

        bindViews();
        setupAiChatButton();
        NetworkStatusBannerHelper.attach(this, findViewById(R.id.networkStatusBanner), null);
        initFragments(savedInstanceState);
        setupBottomNavigation();
        setupBackNavigation();
        updateNavSelection(activeTab);
        updateBottomBarVisibility();
        ActionMessage.consumePending(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        RealtimeProfileManager.getInstance(this).connect();
        AppLock.markForeground();
        if (AppLock.needsUnlock(this)) {
            Intent unlock = AppLock.unlockIntent(this);
            if (unlock != null) {
                AppLock.setPrompting(true);
                unlockLauncher.launch(unlock);
            }
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        RealtimeProfileManager.getInstance(this).disconnect();
        if (!isChangingConfigurations()) {
            AppLock.markBackground();
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        ActionMessage.consumePending(this);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ACTIVE_TAB, activeTab);
        outState.putInt(STATE_PREVIOUS_TAB, previousTab);
    }

    public void openProfileTab() {
        switchTab(TAB_PROFILE, profileFragment, "PROFILE");
    }

    public void openExploreTab() {
        switchTab(TAB_EXPLORE, exploreFragment, "EXPLORE");
    }

    public void openChatTab() {
        switchTab(TAB_CHAT, chatFragment, "CHAT");
    }

    public void openMapTab() {
        switchTab(TAB_MAP, mapFragment, "MAP");
    }

    public void openEventsTab() {
        switchTab(TAB_EVENTS, eventsFragment, "EVENTS");
    }

    /**
     * Opens Explore with a category already selected (e.g. "See All" in the Must-Try Food
     * section). The request is queued on the Explore fragment, so it still applies when the
     * fragment view is created after the tab switch or restored from the back stack.
     */
    public void openExploreTabWithCategory(@Nullable String categoryKey) {
        if (exploreFragment instanceof TravellerExploreFragment) {
            ((TravellerExploreFragment) exploreFragment).selectCategory(categoryKey);
        }
        openExploreTab();
    }

    private void bindViews() {
        ivNavHome = findViewById(R.id.ivNavHome);
        ivNavExplore = findViewById(R.id.ivNavExplore);
        ivNavMap = findViewById(R.id.ivNavMap);
        ivNavEvents = findViewById(R.id.ivNavEvents);
        ivNavProfile = findViewById(R.id.ivNavProfile);

        tvNavHome = findViewById(R.id.tvNavHome);
        tvNavExplore = findViewById(R.id.tvNavExplore);
        tvNavMap = findViewById(R.id.tvNavMap);
        tvNavEvents = findViewById(R.id.tvNavEvents);
        tvNavProfile = findViewById(R.id.tvNavProfile);
    }

    private void initFragments(Bundle savedInstanceState) {
        FragmentManager fm = getSupportFragmentManager();
        if (savedInstanceState == null) {
            activeTab = TAB_HOME;
            previousTab = TAB_HOME;
            homeFragment = new TravellerHomeFragment();
            exploreFragment = new TravellerExploreFragment();
            chatFragment = new TravellerChatFragment();
            mapFragment = new SmartMapFragment();
            eventsFragment = DiscoverListFragment.asTab(DiscoverListFragment.KIND_EVENTS);
            profileFragment = new TravellerProfileFragment();

            fm.beginTransaction()
                    .replace(R.id.navHostFragment, homeFragment, "HOME")
                    .commit();
        } else {
            activeTab = savedInstanceState.getInt(STATE_ACTIVE_TAB, TAB_HOME);
            previousTab = savedInstanceState.getInt(STATE_PREVIOUS_TAB, TAB_HOME);
            homeFragment = fm.findFragmentByTag("HOME");
            if (homeFragment == null) {
                homeFragment = new TravellerHomeFragment();
            }
            exploreFragment = fm.findFragmentByTag("EXPLORE");
            if (exploreFragment == null) {
                exploreFragment = new TravellerExploreFragment();
            }
            chatFragment = fm.findFragmentByTag("CHAT");
            if (chatFragment == null) {
                chatFragment = new TravellerChatFragment();
            }
            mapFragment = fm.findFragmentByTag("MAP");
            if (mapFragment == null) {
                mapFragment = new SmartMapFragment();
            }
            eventsFragment = fm.findFragmentByTag("EVENTS");
            if (eventsFragment == null) {
                eventsFragment = DiscoverListFragment.asTab(DiscoverListFragment.KIND_EVENTS);
            }
            profileFragment = fm.findFragmentByTag("PROFILE");
            if (profileFragment == null) {
                profileFragment = new TravellerProfileFragment();
            }
        }
    }

    private void setupBottomNavigation() {
        LinearLayout navHome = findViewById(R.id.navHome);
        LinearLayout navExplore = findViewById(R.id.navExplore);
        LinearLayout navMap = findViewById(R.id.navMap);
        LinearLayout navEvents = findViewById(R.id.navEvents);
        LinearLayout navProfile = findViewById(R.id.navProfile);

        navHome.setOnClickListener(v -> switchTab(TAB_HOME, homeFragment, "HOME"));
        navExplore.setOnClickListener(v -> switchTab(TAB_EXPLORE, exploreFragment, "EXPLORE"));
        navMap.setOnClickListener(v -> switchTab(TAB_MAP, mapFragment, "MAP"));
        navEvents.setOnClickListener(v -> switchTab(TAB_EVENTS, eventsFragment, "EVENTS"));
        navProfile.setOnClickListener(v -> switchTab(TAB_PROFILE, profileFragment, "PROFILE"));
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                FragmentManager fm = getSupportFragmentManager();
                if (fm.getBackStackEntryCount() > 0) {
                    fm.popBackStack();
                    return;
                }
                if (activeTab == TAB_CHAT) {
                    int target = previousTab == TAB_CHAT ? TAB_HOME : previousTab;
                    switchTab(target, getFragmentForTab(target), getTagForTab(target));
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });
    }

    private void switchTab(int tabIndex, Fragment targetFragment, String tag) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }

        if (activeTab == tabIndex && fm.findFragmentByTag(tag) != null) {
            updateBottomBarVisibility();
            return;
        }
        if (tabIndex == TAB_CHAT && activeTab != TAB_CHAT) {
            previousTab = activeTab;
        }
        activeTab = tabIndex;

        FragmentTransaction tx = fm.beginTransaction();
        tx.replace(R.id.navHostFragment, targetFragment, tag);
        // A bottom tab opens afresh, at the top.
        tx.runOnCommit(scrollMemory::forgetAll);
        tx.commit();

        updateNavSelection(tabIndex);
        updateBottomBarVisibility();
    }

    private void setupAiChatButton() {
        fabAiChat = findViewById(R.id.fabAiChat);
        if (fabAiChat == null) {
            return;
        }
        fabAiChat.setOnClickListener(v -> openChatTab());
        // Any scroll (lists, the Home feed) tucks the button away; it returns once scrolling stops.
        rootMain.getViewTreeObserver().addOnScrollChangedListener(this::onAnyScroll);
        // Every screen change in the host container re-checks where the button belongs.
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                        if (f.getId() == R.id.navHostFragment) {
                            updateAiChatButton();
                        }
                    }
                }, false);
        updateAiChatButton();
    }

    /**
     * The AI chat button belongs to the Home, Explore, Events and Profile tabs only: not on Map,
     * the chat itself or any screen opened from a tab, and not while the keyboard is open.
     */
    private void updateAiChatButton() {
        if (fabAiChat == null) {
            return;
        }
        Fragment screen = getSupportFragmentManager().findFragmentById(R.id.navHostFragment);
        boolean onTabRoot = screen != null
                && (screen == homeFragment
                || screen == exploreFragment
                || screen == eventsFragment
                || screen == profileFragment);
        boolean show = onTabRoot && !imeVisible;
        if (show && fabAiChat.getVisibility() == View.GONE) {
            // Just arrived on a tab: start fully shown and ignore its scroll restoration.
            fabAiChat.removeCallbacks(showAiChatAfterScroll);
            aiChatHiddenForScroll = false;
            fabAiChat.animate().cancel();
            fabAiChat.setAlpha(1f);
            fabAiChat.setScaleX(1f);
            fabAiChat.setScaleY(1f);
            aiChatScrollIgnoreUntilMs = android.os.SystemClock.uptimeMillis() + 400;
        }
        fabAiChat.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void onAnyScroll() {
        if (fabAiChat == null || fabAiChat.getVisibility() == View.GONE
                || android.os.SystemClock.uptimeMillis() < aiChatScrollIgnoreUntilMs) {
            return;
        }
        setAiChatScrollHidden(true);
        fabAiChat.removeCallbacks(showAiChatAfterScroll);
        fabAiChat.postDelayed(showAiChatAfterScroll, 700);
    }

    private void setAiChatScrollHidden(boolean hidden) {
        View fab = fabAiChat;
        if (fab == null || hidden == aiChatHiddenForScroll || fab.getVisibility() == View.GONE) {
            return;
        }
        aiChatHiddenForScroll = hidden;
        fab.animate().cancel();
        if (hidden) {
            fab.setClickable(false);
            fab.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(150).start();
        } else {
            fab.setClickable(true);
            fab.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start();
        }
    }

    private void updateBottomBarVisibility() {
        boolean showBar = activeTab != TAB_CHAT;
        if (bottomNavBar != null) {
            bottomNavBar.setVisibility(showBar ? View.VISIBLE : View.GONE);
        }
        View networkBanner = findViewById(R.id.networkStatusBanner);
        if (networkBanner != null && networkBanner.getLayoutParams() instanceof androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) {
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams lp =
                    (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) networkBanner.getLayoutParams();
            int targetBottomMargin = showBar
                    ? 0
                    : Math.round(68 * getResources().getDisplayMetrics().density);
            if (lp.bottomMargin != targetBottomMargin) {
                lp.bottomMargin = targetBottomMargin;
                networkBanner.setLayoutParams(lp);
            }
        }
        if (rootMain != null) {
            ViewCompat.requestApplyInsets(rootMain);
        }
        updateAiChatButton();
    }

    private Fragment getFragmentForTab(int tab) {
        switch (tab) {
            case TAB_EXPLORE:
                return exploreFragment;
            case TAB_CHAT:
                return chatFragment;
            case TAB_MAP:
                return mapFragment;
            case TAB_EVENTS:
                return eventsFragment;
            case TAB_PROFILE:
                return profileFragment;
            case TAB_HOME:
            default:
                return homeFragment;
        }
    }

    private String getTagForTab(int tab) {
        switch (tab) {
            case TAB_EXPLORE:
                return "EXPLORE";
            case TAB_CHAT:
                return "CHAT";
            case TAB_MAP:
                return "MAP";
            case TAB_EVENTS:
                return "EVENTS";
            case TAB_PROFILE:
                return "PROFILE";
            case TAB_HOME:
            default:
                return "HOME";
        }
    }

    private void updateNavSelection(int selectedTab) {
        int activeColor = Color.WHITE;
        int inactiveColor = ContextCompat.getColor(this, R.color.traveller_nav_inactive);

        setTabState(ivNavHome, tvNavHome, selectedTab == TAB_HOME, activeColor, inactiveColor);
        setTabState(ivNavExplore, tvNavExplore, selectedTab == TAB_EXPLORE, activeColor, inactiveColor);
        setTabState(ivNavMap, tvNavMap, selectedTab == TAB_MAP, activeColor, inactiveColor);
        setTabState(ivNavEvents, tvNavEvents, selectedTab == TAB_EVENTS, activeColor, inactiveColor);
        setTabState(ivNavProfile, tvNavProfile, selectedTab == TAB_PROFILE, activeColor, inactiveColor);
    }

    private void setTabState(
            ImageView icon,
            TextView label,
            boolean selected,
            int activeColor,
            int inactiveColor
    ) {
        int color = selected ? activeColor : inactiveColor;
        icon.setColorFilter(color);
        label.setTextColor(color);
        label.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
    }
}
