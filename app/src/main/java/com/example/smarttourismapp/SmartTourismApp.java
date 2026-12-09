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
        NetworkStatusMonitor.init(this);
        DestinationRepository.init(this);
        ThemeManager.applySavedTheme(this);
        LocaleHelper.applySavedLocale(this);
        com.example.smarttourismapp.ui.notifications.TravelNotifier.init(this);
    }
}
