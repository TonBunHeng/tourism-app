package com.example.smarttourismapp;

import android.app.Application;

import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.NetworkStatusMonitor;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.example.smarttourismapp.utils.ThemeManager;

public class SmartTourismApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ApiClient.init(this);
        // Glide gives up on an image after 2.5 s by default. Uploaded photos are often 1 MB+
        // and the dev server answers one request at a time, so they failed intermittently.
        com.bumptech.glide.Glide.init(this, new com.bumptech.glide.GlideBuilder()
                .setDefaultRequestOptions(new com.bumptech.glide.request.RequestOptions().timeout(15_000)));
        NetworkStatusMonitor.init(this);
        DestinationRepository.init(this);
        ThemeManager.applySavedTheme(this);
        LocaleHelper.applySavedLocale(this);
        com.example.smarttourismapp.ui.notifications.TravelNotifier.init(this);
    }
}
