package com.example.smarttourismapp.ui.traveller;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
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

public class TravellerMainActivity extends AppCompatActivity {

    private static final String STATE_ACTIVE_TAB = "state_active_tab";

    private static final int TAB_HOME = 0;
    private static final int TAB_EXPLORE = 1;
    private static final int TAB_CHAT = 2;
    private static final int TAB_SAVED = 3;
    private static final int TAB_PROFILE = 4;

    private ImageView ivNavHome, ivNavExplore, ivNavChat, ivNavSaved, ivNavProfile;
    private TextView tvNavHome, tvNavExplore, tvNavChat, tvNavSaved, tvNavProfile;

    private Fragment homeFragment;
    private Fragment exploreFragment;
    private Fragment chatFragment;
    private Fragment savedFragment;
    private Fragment profileFragment;

    private int activeTab = TAB_HOME;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(ContextCompat.getColor(this, R.color.traveller_navy)),
                SystemBarStyle.dark(ContextCompat.getColor(this, R.color.traveller_navy))
        );
        setContentView(R.layout.activity_traveller_main);

        final LinearLayout bottomNavBar = findViewById(R.id.bottomNavBar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);

            if (bottomNavBar != null) {
                int baseBottom = Math.round(10 * getResources().getDisplayMetrics().density);
                bottomNavBar.setPadding(
                        bottomNavBar.getPaddingLeft(),
                        bottomNavBar.getPaddingTop(),
                        bottomNavBar.getPaddingRight(),
                        baseBottom + systemBars.bottom
                );
            }
            return insets;
        });

        bindViews();
        initFragments(savedInstanceState);
        setupBottomNavigation();
        updateNavSelection(activeTab);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ACTIVE_TAB, activeTab);
    }

    private void bindViews() {
        ivNavHome = findViewById(R.id.ivNavHome);
        ivNavExplore = findViewById(R.id.ivNavExplore);
        ivNavChat = findViewById(R.id.ivNavChat);
        ivNavSaved = findViewById(R.id.ivNavSaved);
        ivNavProfile = findViewById(R.id.ivNavProfile);

        tvNavHome = findViewById(R.id.tvNavHome);
        tvNavExplore = findViewById(R.id.tvNavExplore);
        tvNavChat = findViewById(R.id.tvNavChat);
        tvNavSaved = findViewById(R.id.tvNavSaved);
        tvNavProfile = findViewById(R.id.tvNavProfile);
    }

    private void initFragments(Bundle savedInstanceState) {
        FragmentManager fm = getSupportFragmentManager();
        if (savedInstanceState == null) {
            activeTab = TAB_HOME;
            homeFragment = new TravellerHomeFragment();
            exploreFragment = new TravellerExploreFragment();
            chatFragment = TravellerPlaceholderFragment.newInstance(
                    "Chat Assistant",
                    "Ask AI for custom itineraries, ferry times, and temple tips.",
                    R.drawable.ic_nav_chat
            );
            savedFragment = TravellerPlaceholderFragment.newInstance(
                    "Saved Places",
                    "Your bookmarked beaches, temples, and packages appear here.",
                    R.drawable.ic_nav_saved
            );
            profileFragment = TravellerPlaceholderFragment.newInstance(
                    "Profile",
                    "linart • Siem Reap, Cambodia",
                    R.drawable.ic_nav_profile
            );

            fm.beginTransaction()
                    .replace(R.id.navHostFragment, homeFragment, "HOME")
                    .commit();
        } else {
            activeTab = savedInstanceState.getInt(STATE_ACTIVE_TAB, TAB_HOME);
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
                chatFragment = TravellerPlaceholderFragment.newInstance(
                        "Chat Assistant",
                        "Ask AI for custom itineraries, ferry times, and temple tips.",
                        R.drawable.ic_nav_chat
                );
            }
            savedFragment = fm.findFragmentByTag("SAVED");
            if (savedFragment == null) {
                savedFragment = TravellerPlaceholderFragment.newInstance(
                        "Saved Places",
                        "Your bookmarked beaches, temples, and packages appear here.",
                        R.drawable.ic_nav_saved
                );
            }
            profileFragment = fm.findFragmentByTag("PROFILE");
            if (profileFragment == null) {
                profileFragment = TravellerPlaceholderFragment.newInstance(
                        "Profile",
                        "linart • Siem Reap, Cambodia",
                        R.drawable.ic_nav_profile
                );
            }
        }
    }

    private void setupBottomNavigation() {
        LinearLayout navHome = findViewById(R.id.navHome);
        LinearLayout navExplore = findViewById(R.id.navExplore);
        LinearLayout navChat = findViewById(R.id.navChat);
        LinearLayout navSaved = findViewById(R.id.navSaved);
        LinearLayout navProfile = findViewById(R.id.navProfile);

        navHome.setOnClickListener(v -> switchTab(TAB_HOME, homeFragment, "HOME"));
        navExplore.setOnClickListener(v -> switchTab(TAB_EXPLORE, exploreFragment, "EXPLORE"));
        navChat.setOnClickListener(v -> switchTab(TAB_CHAT, chatFragment, "CHAT"));
        navSaved.setOnClickListener(v -> switchTab(TAB_SAVED, savedFragment, "SAVED"));
        navProfile.setOnClickListener(v -> switchTab(TAB_PROFILE, profileFragment, "PROFILE"));
    }

    private void switchTab(int tabIndex, Fragment targetFragment, String tag) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }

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
        setTabState(ivNavExplore, tvNavExplore, selectedTab == TAB_EXPLORE, activeColor, inactiveColor);
        setTabState(ivNavChat, tvNavChat, selectedTab == TAB_CHAT, activeColor, inactiveColor);
        setTabState(ivNavSaved, tvNavSaved, selectedTab == TAB_SAVED, activeColor, inactiveColor);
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
