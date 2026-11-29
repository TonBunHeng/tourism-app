package com.example.smarttourismapp.data.remote;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public final class RealtimeSyncBus {

    private static volatile RealtimeSyncBus instance;

    private final MutableLiveData<Long> placesVersion = new MutableLiveData<>(0L);
    private final MutableLiveData<Long> notificationsVersion = new MutableLiveData<>(0L);
    private final MutableLiveData<Long> businessVersion = new MutableLiveData<>(0L);

    private RealtimeSyncBus() {
    }

    public static RealtimeSyncBus getInstance() {
        if (instance == null) {
            synchronized (RealtimeSyncBus.class) {
                if (instance == null) {
                    instance = new RealtimeSyncBus();
                }
            }
        }
        return instance;
    }

    public LiveData<Long> getPlacesVersion() {
        return placesVersion;
    }

    public LiveData<Long> getNotificationsVersion() {
        return notificationsVersion;
    }

    public LiveData<Long> getBusinessVersion() {
        return businessVersion;
    }

    public void notifyPlacesChanged() {
        long current = placesVersion.getValue() != null ? placesVersion.getValue() : 0L;
        placesVersion.postValue(current + 1);
    }

    public void notifyNotificationsChanged() {
        long current = notificationsVersion.getValue() != null ? notificationsVersion.getValue() : 0L;
        notificationsVersion.postValue(current + 1);
    }

    public void notifyBusinessChanged() {
        long current = businessVersion.getValue() != null ? businessVersion.getValue() : 0L;
        businessVersion.postValue(current + 1);
    }
}
