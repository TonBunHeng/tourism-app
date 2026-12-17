package com.example.smarttourismapp.ui.business;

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
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.RealtimeProfileManager;
import com.example.smarttourismapp.ui.business.owner.OwnerDashboardFragment;
import com.example.smarttourismapp.ui.business.owner.OwnerReviewsTabFragment;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.common.network.NetworkStatusBannerHelper;

public class BusinessMainActivity extends AppCompatActivity {

    private static final String STATE_ACTIVE_TAB = "state_business_active_tab";

    public static final int TAB_HOME = 0;
    public static final int TAB_DASHBOARD = 1;
//    public static final int TAB_MESSAGE = 2;
    public static final int TAB_REVIEW = 3;
    public static final int TAB_PROFILE = 4;

    private View rootMain;
    private View navHostFragment;
    private LinearLayout bottomNavBar;
    private ImageView ivNavHome, ivNavDashboard, ivNavReview, ivNavProfile;
    private TextView tvNavHome, tvNavDashboard, tvNavReview, tvNavProfile;

    private Fragment homeFragment;
    private Fragment dashboardFragment;
//    private Fragment messageFragment;
    private Fragment reviewFragment;
    private Fragment profileFragment;

    private int activeTab = TAB_HOME;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyNavyTopBarStyle();
        setContentView(R.layout.activity_business_main);

        rootMain = findViewById(R.id.main);
        navHostFragment = findViewById(R.id.navHostFragment);
        bottomNavBar = findViewById(R.id.bottomNavBar);

        ViewCompat.setOnApplyWindowInsetsListener(rootMain, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());

            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);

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
                int navHeight = (bottomNavBar != null && bottomNavBar.getHeight() > 0)
                        ? bottomNavBar.getHeight()
                        : Math.round(56 * getResources().getDisplayMetrics().density) + navBottomPadding;
                int hostImePadding = Math.max(0, ime.bottom - navHeight);
                navHostFragment.setPadding(0, 0, 0, hostImePadding);
            }
            return insets;
        });

        bindViews();
        NetworkStatusBannerHelper.attach(this, findViewById(R.id.networkStatusBanner), null);
        initFragments(savedInstanceState);
        setupBottomNavigation();
        setupBackNavigation();
        updateNavSelection(activeTab);
        ActionMessage.consumePending(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        RealtimeProfileManager.getInstance(this).connect();
    }

    @Override
    protected void onStop() {
        super.onStop();
        RealtimeProfileManager.getInstance(this).disconnect();
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        ActionMessage.consumePending(this);
    }

//        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
//            Fragment current = getSupportFragmentManager().findFragmentById(R.id.navHostFragment);
//            if (current instanceof BusinessChatDetailFragment) {
//                applyNavyTopBarStyle();
//            } else {
//                applyLightTopBarStyle();
//            }
//        });

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ACTIVE_TAB, activeTab);
    }

    public void openDashboardTab() {
        switchTab(TAB_DASHBOARD, dashboardFragment, "BIZ_DASHBOARD");
    }

//    public void openMessageTab() {
//        switchTab(TAB_MESSAGE, messageFragment, "BIZ_MESSAGE");
//    }

    public void openReviewTab() {
        switchTab(TAB_REVIEW, reviewFragment, "BIZ_REVIEW");
    }

    public void openProfileTab() {
        switchTab(TAB_PROFILE, profileFragment, "BIZ_PROFILE");
    }

    public void openNotificationsScreen() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.navHostFragment, new BusinessNotificationFragment(), "BIZ_NOTIFICATIONS")
                .addToBackStack("BIZ_NOTIFICATIONS")
                .commit();
    }

    public void openReviewSearchScreen() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.navHostFragment, new BusinessReviewSearchFragment(), "BIZ_REVIEW_SEARCH")
                .addToBackStack("BIZ_REVIEW_SEARCH")
                .commit();
    }

    public void openSubScreen(@NonNull Fragment fragment, @NonNull String tag) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.navHostFragment, fragment, tag)
                .addToBackStack(tag)
                .commit();
    }

//    public void openChatDetail(@NonNull BusinessConversation conversation) {
//        BusinessChatDetailFragment detailFragment = BusinessChatDetailFragment.newInstance(
//                conversation.getInitials(),
//                conversation.getSenderName(),
//                conversation.isOnline()
//        );
//        applyNavyTopBarStyle();
//        getSupportFragmentManager().beginTransaction()
//                .replace(R.id.navHostFragment, detailFragment, "BIZ_CHAT_DETAIL")
//                .addToBackStack("BIZ_CHAT_DETAIL")
//                .commit();
//    }

    private void applyNavyTopBarStyle() {
        int screenBg = ContextCompat.getColor(this, R.color.traveller_screen_bg);
        int navyColor = ContextCompat.getColor(this, R.color.traveller_navy);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.auto(screenBg, screenBg),
                SystemBarStyle.dark(navyColor)
        );
        if (rootMain != null) {
            rootMain.setBackgroundColor(screenBg);
        }
    }

//    private void applyNavyTopBarStyle() {
//        int navyColor = ContextCompat.getColor(this, R.color.traveller_navy);
//        EdgeToEdge.enable(
//                this,
//                SystemBarStyle.dark(navyColor),
//                SystemBarStyle.dark(navyColor)
//        );
//        if (rootMain != null) {
//            rootMain.setBackgroundColor(navyColor);
//        }
//    }

    private void bindViews() {
        ivNavHome = findViewById(R.id.ivNavHome);
        ivNavDashboard = findViewById(R.id.ivNavDashboard);
//        ivNavMessage = findViewById(R.id.ivNavMessage);
        ivNavReview = findViewById(R.id.ivNavReview);
        ivNavProfile = findViewById(R.id.ivNavProfile);

        tvNavHome = findViewById(R.id.tvNavHome);
        tvNavDashboard = findViewById(R.id.tvNavDashboard);
//        tvNavMessage = findViewById(R.id.tvNavMessage);
        tvNavReview = findViewById(R.id.tvNavReview);
        tvNavProfile = findViewById(R.id.tvNavProfile);
    }

    private void initFragments(Bundle savedInstanceState) {
        FragmentManager fm = getSupportFragmentManager();
        if (savedInstanceState == null) {
            activeTab = TAB_HOME;
            homeFragment = new BusinessHomeFragment();
            dashboardFragment = new OwnerDashboardFragment();
//            messageFragment = new BusinessMessageFragment();
            reviewFragment = new OwnerReviewsTabFragment();
            profileFragment = new BusinessProfileFragment();

            fm.beginTransaction()
                    .replace(R.id.navHostFragment, homeFragment, "BIZ_HOME")
                    .commit();
        } else {
            activeTab = savedInstanceState.getInt(STATE_ACTIVE_TAB, TAB_HOME);
            homeFragment = fm.findFragmentByTag("BIZ_HOME");
            if (homeFragment == null) {
                homeFragment = new BusinessHomeFragment();
            }
            dashboardFragment = fm.findFragmentByTag("BIZ_DASHBOARD");
            if (dashboardFragment == null) {
                dashboardFragment = new OwnerDashboardFragment();
            }
//            messageFragment = fm.findFragmentByTag("BIZ_MESSAGE");
//            if (messageFragment == null) {
//                messageFragment = new BusinessMessageFragment();
//            }
            reviewFragment = fm.findFragmentByTag("BIZ_REVIEW");
            if (reviewFragment == null) {
                reviewFragment = new OwnerReviewsTabFragment();
            }
            profileFragment = fm.findFragmentByTag("BIZ_PROFILE");
            if (profileFragment == null) {
                profileFragment = new BusinessProfileFragment();
            }
        }
    }

    private void setupBottomNavigation() {
        LinearLayout navHome = findViewById(R.id.navHome);
        LinearLayout navDashboard = findViewById(R.id.navDashboard);
//        LinearLayout navMessage = findViewById(R.id.navMessage);
        LinearLayout navReview = findViewById(R.id.navReview);
        LinearLayout navProfile = findViewById(R.id.navProfile);

        navHome.setOnClickListener(v -> switchTab(TAB_HOME, homeFragment, "BIZ_HOME"));
        navDashboard.setOnClickListener(v -> switchTab(TAB_DASHBOARD, dashboardFragment, "BIZ_DASHBOARD"));
//        navMessage.setOnClickListener(v -> switchTab(TAB_MESSAGE, messageFragment, "BIZ_MESSAGE"));
        navReview.setOnClickListener(v -> switchTab(TAB_REVIEW, reviewFragment, "BIZ_REVIEW"));
        navProfile.setOnClickListener(v -> switchTab(TAB_PROFILE, profileFragment, "BIZ_PROFILE"));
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
                if (activeTab != TAB_HOME) {
                    switchTab(TAB_HOME, homeFragment, "BIZ_HOME");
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
        applyNavyTopBarStyle();

        if (activeTab == tabIndex && fm.findFragmentByTag(tag) != null) {
            return;
        }
        activeTab = tabIndex;

        FragmentTransaction tx = fm.beginTransaction();
        tx.replace(R.id.navHostFragment, targetFragment, tag);
        tx.commit();

        updateNavSelection(tabIndex);
    }

    private void updateNavSelection(int selectedTab) {
        int activeColor = Color.WHITE;
        int inactiveColor = ContextCompat.getColor(this, R.color.traveller_nav_inactive);

        setTabState(ivNavHome, tvNavHome, selectedTab == TAB_HOME, activeColor, inactiveColor);
        setTabState(ivNavDashboard, tvNavDashboard, selectedTab == TAB_DASHBOARD, activeColor, inactiveColor);
//        setTabState(ivNavMessage, tvNavMessage, selectedTab == TAB_MESSAGE, activeColor, inactiveColor);
        setTabState(ivNavReview, tvNavReview, selectedTab == TAB_REVIEW, activeColor, inactiveColor);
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
