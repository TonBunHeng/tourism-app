package com.example.smarttourismapp.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.smarttourismapp.model.BusinessNotification;
import com.example.smarttourismapp.model.BusinessReview;

import java.util.ArrayList;
import java.util.List;

public class BusinessRepository {

    private static final String PREF_NAME = "business_settings_prefs";
    private static final String KEY_BUSINESS_NAME = "biz_name";
    private static final String KEY_OPERATING_HOURS = "biz_hours";
    private static final String KEY_LOCATION = "biz_location";
    private static final String KEY_CURRENCY = "biz_currency";
    private static final String KEY_AUTO_ACCEPT_ORDERS = "biz_auto_accept";
    private static final String KEY_AUTO_FLAG_REVIEWS = "biz_auto_flag";
    private static final String KEY_NOTIFICATIONS_ENABLED = "biz_notif_enabled";
    private static final String KEY_TWO_FACTOR_ENABLED = "biz_two_factor";
    private static final String KEY_BIOMETRIC_LOCK = "biz_biometric_lock";

    private static BusinessRepository instance;

    private final List<BusinessReview> reviews = new ArrayList<>();
    private final List<BusinessNotification> notifications = new ArrayList<>();

    private BusinessRepository() {
        seedReviews();
        seedNotifications();
    }

    public static synchronized BusinessRepository getInstance() {
        if (instance == null) {
            instance = new BusinessRepository();
        }
        return instance;
    }

    private void seedReviews() {
        reviews.clear();
        reviews.add(new BusinessReview(
                "1",
                "SK",
                "Sophea Kim",
                "25m ago",
                "2.0",
                "Pub Street Branch",
                true,
                "ISSUE: FOOD DELIVERY & PACKAGING",
                "The tuk-tuk delivery took over 45 minutes to arrive near Wat Bo. The soup packaging was slightly leaking. Please fix the tamper seals."
        ));
        reviews.add(new BusinessReview(
                "2",
                "DS",
                "Dara Sok",
                "1h ago",
                "5.0",
                "Old Market Branch",
                false,
                "HIGHLIGHT: SERVICE & HOSPITALITY",
                "Amazing Khmer breakfast set and super friendly staff. Our tour group loved the iced coffee and quick table service.",
                "Thank you Dara! We shared your kind note with our Old Market morning team."
        ));
        reviews.add(new BusinessReview(
                "3",
                "VM",
                "Vanna Meas",
                "3h ago",
                "4.9",
                "Wat Bo Branch",
                false,
                "HIGHLIGHT: TOUR COORDINATION",
                "Smooth sunrise Angkor tuk-tuk pickup arranged right on time. Clean vehicle and very helpful local guide."
        ));
        reviews.add(new BusinessReview(
                "4",
                "ML",
                "Maly Lim",
                "5h ago",
                "2.5",
                "Old Market Branch",
                true,
                "ISSUE: QUEUE WAIT TIME",
                "Lunch rush seating took 25 minutes even with a reservation. Staff were polite, but table turnover needs better coordination."
        ));
        reviews.add(new BusinessReview(
                "5",
                "RC",
                "Rithy Chan",
                "Yesterday",
                "4.8",
                "Pub Street Branch",
                false,
                "HIGHLIGHT: EVENING AMBIANCE",
                "Great rooftop dining atmosphere after visiting the night market. Fish Amok and mango sticky rice were fresh and well plated."
        ));
        reviews.add(new BusinessReview(
                "6",
                "KL",
                "Kanya Ly",
                "2d ago",
                "4.7",
                "Wat Bo Branch",
                false,
                "HIGHLIGHT: STAFF RESPONSIVENESS",
                "Quickly accommodated our dietary requests and helped arrange airport transfer details for our hotel guests."
        ));
    }

    private void seedNotifications() {
        notifications.clear();
        notifications.add(new BusinessNotification(
                "n1",
                BusinessNotification.TYPE_ORDER,
                "Order Fulfillment",
                "12 orders queued for 5:00 PM dispatch",
                "Warehouse A packing list is complete. 3 staff members are assigned for evening tuk-tuk & courier handoff.",
                "10m ago",
                "Warehouse A",
                "TODAY",
                true
        ));
        notifications.add(new BusinessNotification(
                "n2",
                BusinessNotification.TYPE_REVIEW,
                "Customer Feedback",
                "New 2.0★ complaint from Sophea Kim",
                "Reported delayed delivery and soup packaging leak at Pub Street Branch. Recommended response within 2 hours.",
                "25m ago",
                "Pub Street Branch",
                "TODAY",
                true
        ));
        notifications.add(new BusinessNotification(
                "n3",
                BusinessNotification.TYPE_SYSTEM,
                "Inventory Alert",
                "Low stock: Khmer Breakfast Bundle",
                "Old Market Branch has 8 portions remaining for tomorrow's sunrise tour group.",
                "1h ago",
                "Old Market Branch",
                "TODAY",
                true
        ));
        notifications.add(new BusinessNotification(
                "n4",
                BusinessNotification.TYPE_SYSTEM,
                "Team & Shifts",
                "Maya Chen confirmed Friday shift",
                "Pub Street evening roster is fully covered with 4 floor staff and 2 kitchen leads.",
                "3h ago",
                "Pub Street Branch",
                "TODAY",
                false
        ));
        notifications.add(new BusinessNotification(
                "n5",
                BusinessNotification.TYPE_ORDER,
                "Payout Settled",
                "Weekly settlement of $3,850 processed",
                "Tour package & dining payouts were transferred to your ABA Business account.",
                "Yesterday",
                "All Branches",
                "EARLIER",
                false
        ));
        notifications.add(new BusinessNotification(
                "n6",
                BusinessNotification.TYPE_REVIEW,
                "Customer Highlight",
                "Dara Sok left a 5.0★ recommendation",
                "Praised the Khmer breakfast set and fast table service for their tour group.",
                "Yesterday",
                "Old Market Branch",
                "EARLIER",
                false
        ));
    }

    public List<BusinessReview> getReviews() {
        return reviews;
    }

    public int getPendingReplyCount() {
        int count = 0;
        for (BusinessReview r : reviews) {
            if (!r.hasOwnerReply()) {
                count++;
            }
        }
        return count;
    }

    public List<BusinessNotification> getNotifications() {
        return notifications;
    }

    public int getUnreadNotificationCount() {
        int count = 0;
        for (BusinessNotification n : notifications) {
            if (n.isUnread()) {
                count++;
            }
        }
        return count;
    }

    public void markNotificationRead(String id) {
        for (BusinessNotification n : notifications) {
            if (n.getId().equals(id)) {
                n.setUnread(false);
                break;
            }
        }
    }

    public void markAllNotificationsRead() {
        for (BusinessNotification n : notifications) {
            n.setUnread(false);
        }
    }

    private SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getBusinessName(Context context) {
        return getPrefs(context).getString(KEY_BUSINESS_NAME, "KH Tourism & Dining Group");
    }

    public String getOperatingHours(Context context) {
        return getPrefs(context).getString(KEY_OPERATING_HOURS, "07:00 AM – 10:00 PM");
    }

    public String getLocation(Context context) {
        return getPrefs(context).getString(KEY_LOCATION, "Siem Reap, Cambodia");
    }

    public String getCurrency(Context context) {
        return getPrefs(context).getString(KEY_CURRENCY, "USD ($)");
    }

    public void saveBusinessSettings(
            Context context,
            String businessName,
            String operatingHours,
            String location,
            String currency
    ) {
        getPrefs(context).edit()
                .putString(KEY_BUSINESS_NAME, businessName)
                .putString(KEY_OPERATING_HOURS, operatingHours)
                .putString(KEY_LOCATION, location)
                .putString(KEY_CURRENCY, currency)
                .apply();
    }

    public void setCurrency(Context context, String currency) {
        getPrefs(context).edit().putString(KEY_CURRENCY, currency).apply();
    }

    public boolean isAutoAcceptOrders(Context context) {
        return getPrefs(context).getBoolean(KEY_AUTO_ACCEPT_ORDERS, true);
    }

    public void setAutoAcceptOrders(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_ACCEPT_ORDERS, enabled).apply();
    }

    public boolean isAutoFlagReviews(Context context) {
        return getPrefs(context).getBoolean(KEY_AUTO_FLAG_REVIEWS, true);
    }

    public void setAutoFlagReviews(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_FLAG_REVIEWS, enabled).apply();
    }

    public boolean isNotificationsEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public void setNotificationsEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }

    public boolean isTwoFactorEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_TWO_FACTOR_ENABLED, true);
    }

    public void setTwoFactorEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_TWO_FACTOR_ENABLED, enabled).apply();
    }

    public boolean isBiometricLockEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_BIOMETRIC_LOCK, false);
    }

    public void setBiometricLockEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply();
    }
}
