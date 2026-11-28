package com.example.smarttourismapp;

import android.app.Application;

import com.example.smarttourismapp.utils.LocaleHelper;
import com.example.smarttourismapp.utils.ThemeManager;

public class SmartTourismApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.applySavedTheme(this);
        LocaleHelper.applySavedLocale(this);
    }
}
