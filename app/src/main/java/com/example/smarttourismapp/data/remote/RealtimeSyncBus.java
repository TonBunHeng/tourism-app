package com.example.smarttourismapp.data.remote;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/**
 * Event bus for essential real-time updates (notifications and business owner live metrics).
 */
public final class RealtimeSyncBus {

    private static volatile RealtimeSyncBus instance;

    private final MutableLiveData<Long> notificationsVersion = new MutableLiveData<>(0L);
    private final MutableLiveData<Long> businessVersion = new MutableLiveData<>(0L);
    private final MutableLiveData<Integer> unreadNotificationsCount = new MutableLiveData<>(0);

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

    public LiveData<Long> getNotificationsVersion() {
        return notificationsVersion;
    }

    public LiveData<Long> getBusinessVersion() {
        return businessVersion;
    }

    public LiveData<Integer> getUnreadNotificationsCount() {
        return unreadNotificationsCount;
    }

    public void setUnreadNotificationsCount(int count) {
        int safeCount = Math.max(0, count);
        com.example.smarttourismapp.ui.notifications.TravelNotifier.onUnreadCount(safeCount);
        Integer current = unreadNotificationsCount.getValue();
        if (current == null || current != safeCount) {
            unreadNotificationsCount.postValue(safeCount);
        }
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
