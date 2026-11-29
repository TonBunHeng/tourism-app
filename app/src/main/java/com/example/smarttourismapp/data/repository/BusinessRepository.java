package com.example.smarttourismapp.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.requests.SupportTicketRequest;
import com.example.smarttourismapp.data.remote.requests.UpdatePayoutCurrencyRequest;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.BusinessBookingStatsDto;
import com.example.smarttourismapp.data.remote.response.BusinessBranchDto;
import com.example.smarttourismapp.data.remote.response.BusinessPayoutsDto;
import com.example.smarttourismapp.data.remote.response.BusinessProfileData;
import com.example.smarttourismapp.data.remote.response.BusinessTeamDto;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.remote.response.SupportTicketDto;
import com.example.smarttourismapp.model.BusinessNotification;
import com.example.smarttourismapp.model.BusinessReview;
import com.example.smarttourismapp.utils.MultipartImageHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BusinessRepository {

    public interface ApiCallback<T> {
        void onSuccess(T data, boolean fromRemote);
        void onError(String message);
    }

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
    private final List<SupportTicketDto> cachedTickets = new ArrayList<>();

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
                "Smooth sunrise Angkor tour pickup arranged right on time. Clean vehicle and very helpful local guide."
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

    // ==================== Remote Business Sub-Screen APIs ====================

    public void fetchBranches(
            @NonNull Context context,
            @NonNull ApiCallback<List<BusinessBranchDto>> callback
    ) {
        ApiClient.init(context);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            callback.onError("Not signed in");
            return;
        }
        ApiClient.getApiService().getBusinessBranches().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<BusinessBranchDto>>> call,
                    @NonNull Response<ApiResponse<List<BusinessBranchDto>>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    List<BusinessBranchDto> data = response.body().getData();
                    callback.onSuccess(data != null ? data : new ArrayList<>(), true);
                    return;
                }
                if (response.code() == 404 || response.code() == 405) {
                    fetchBranchesFromProfile(callback);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Unable to load branches."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<BusinessBranchDto>>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    private void fetchBranchesFromProfile(@NonNull ApiCallback<List<BusinessBranchDto>> callback) {
        ApiClient.getApiService().getBusinessProfile().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessProfileData>> call,
                    @NonNull Response<ApiResponse<BusinessProfileData>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    BusinessProfileData data = response.body().getData();
                    List<BusinessBranchDto> branches = new ArrayList<>();
                    if (data != null && data.getBusinesses() != null) {
                        for (BusinessProfileData.BusinessItemDto item : data.getBusinesses()) {
                            branches.add(BusinessBranchDto.fromBusinessItem(item));
                        }
                    }
                    callback.onSuccess(branches, true);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Unable to load business locations."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessProfileData>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void uploadBranchImage(
            @NonNull Context context,
            long branchId,
            @NonNull File imageFile,
            @NonNull ApiCallback<BusinessBranchDto> callback
    ) {
        ApiClient.init(context);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            callback.onError("Please sign in to upload branch images.");
            return;
        }
        MultipartBody.Part imagePart = MultipartImageHelper.createImagePart("image", imageFile);
        ApiClient.getApiService().uploadBranchImage(branchId, imagePart).enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessBranchDto>> call,
                    @NonNull Response<ApiResponse<BusinessBranchDto>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), true);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Failed to upload location image."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessBranchDto>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error while uploading image.");
            }
        });
    }

    public void uploadPlaceImage(
            @NonNull Context context,
            long placeId,
            @NonNull File imageFile,
            @Nullable String title,
            @NonNull ApiCallback<PlaceDto> callback
    ) {
        ApiClient.init(context);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            callback.onError("Please sign in to upload place images.");
            return;
        }
        MultipartBody.Part imagePart = MultipartImageHelper.createImagePart("image", imageFile);
        RequestBody titlePart = MultipartImageHelper.createTextPart(title);
        ApiClient.getApiService().uploadPlaceImage(placeId, imagePart, titlePart).enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<PlaceDto>> call,
                    @NonNull Response<ApiResponse<PlaceDto>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), true);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Failed to upload place photo."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<PlaceDto>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error while uploading photo.");
            }
        });
    }

    public void fetchPayouts(
            @NonNull Context context,
            @NonNull ApiCallback<BusinessPayoutsDto> callback
    ) {
        ApiClient.init(context);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            callback.onError("Not signed in");
            return;
        }
        ApiClient.getApiService().getBusinessPayouts().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessPayoutsDto>> call,
                    @NonNull Response<ApiResponse<BusinessPayoutsDto>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()
                        && response.body().getData() != null) {
                    BusinessPayoutsDto data = response.body().getData();
                    if (data.getCurrency() != null && !data.getCurrency().isEmpty()) {
                        setCurrency(context, data.getCurrency());
                    }
                    callback.onSuccess(data, true);
                    return;
                }
                if (response.code() == 404 || response.code() == 405) {
                    fetchPayoutsFromStats(context, callback);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Unable to load payouts."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessPayoutsDto>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    private void fetchPayoutsFromStats(
            @NonNull Context context,
            @NonNull ApiCallback<BusinessPayoutsDto> callback
    ) {
        ApiClient.getApiService().getBusinessBookingStats().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessBookingStatsDto>> call,
                    @NonNull Response<ApiResponse<BusinessBookingStatsDto>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()
                        && response.body().getData() != null) {
                    BusinessBookingStatsDto stats = response.body().getData();
                    String currency = stats.getCurrency() != null && !stats.getCurrency().isEmpty()
                            ? stats.getCurrency()
                            : getCurrency(context);
                    List<BusinessPayoutsDto.SettlementItemDto> items = new ArrayList<>();
                    if (stats.getTotalRevenue() > 0) {
                        items.add(new BusinessPayoutsDto.SettlementItemDto(
                                1L,
                                "Booking Revenue Settlement",
                                "Current Cycle",
                                stats.getCompletedBookings() + " completed bookings",
                                stats.getTotalRevenue(),
                                currency,
                                "Processed"
                        ));
                    }
                    BusinessPayoutsDto synthesized = new BusinessPayoutsDto(
                            stats.getTotalRevenue(),
                            "Next Scheduled Friday, 10:00 AM",
                            currency,
                            new BusinessPayoutsDto.SettlementAccountDto(
                                    "ABA Business •••• 4829",
                                    "4829",
                                    "KHQR, Visa & Mastercard enabled",
                                    true
                            ),
                            items
                    );
                    callback.onSuccess(synthesized, true);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Unable to load payout statistics."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessBookingStatsDto>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void updatePayoutCurrency(
            @NonNull Context context,
            @NonNull String currency,
            @NonNull ApiCallback<BusinessPayoutsDto> callback
    ) {
        ApiClient.init(context);
        setCurrency(context, currency);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            callback.onSuccess(null, false);
            return;
        }
        ApiClient.getApiService().updatePayoutCurrency(new UpdatePayoutCurrencyRequest(currency))
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<BusinessPayoutsDto>> call,
                            @NonNull Response<ApiResponse<BusinessPayoutsDto>> response
                    ) {
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            callback.onSuccess(response.body().getData(), true);
                            return;
                        }
                        if (response.code() == 404 || response.code() == 405) {
                            callback.onSuccess(null, false);
                            return;
                        }
                        callback.onError(ApiClient.parseErrorMessage(response, "Currency updated locally."));
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<BusinessPayoutsDto>> call, @NonNull Throwable t) {
                        callback.onError(t.getMessage() != null ? t.getMessage() : "Saved locally");
                    }
                });
    }

    public void fetchTeam(
            @NonNull Context context,
            @NonNull ApiCallback<BusinessTeamDto> callback
    ) {
        ApiClient.init(context);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            callback.onError("Not signed in");
            return;
        }
        ApiClient.getApiService().getBusinessTeam().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessTeamDto>> call,
                    @NonNull Response<ApiResponse<BusinessTeamDto>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()
                        && response.body().getData() != null) {
                    callback.onSuccess(response.body().getData(), true);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Unable to load team roster."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessTeamDto>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void fetchSupportTickets(
            @NonNull Context context,
            @NonNull ApiCallback<List<SupportTicketDto>> callback
    ) {
        ApiClient.init(context);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            callback.onSuccess(new ArrayList<>(cachedTickets), false);
            return;
        }
        ApiClient.getApiService().getSupportTickets().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<SupportTicketDto>>> call,
                    @NonNull Response<ApiResponse<List<SupportTicketDto>>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    List<SupportTicketDto> data = response.body().getData();
                    cachedTickets.clear();
                    if (data != null) {
                        cachedTickets.addAll(data);
                    }
                    callback.onSuccess(new ArrayList<>(cachedTickets), true);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Unable to load support tickets."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<SupportTicketDto>>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
            }
        });
    }

    public void submitSupportTicket(
            @NonNull Context context,
            @NonNull String subject,
            @NonNull String message,
            @NonNull String category,
            @NonNull ApiCallback<SupportTicketDto> callback
    ) {
        ApiClient.init(context);
        if (!SessionManager.getInstance(context).isLoggedIn()) {
            SupportTicketDto localTicket = new SupportTicketDto(
                    System.currentTimeMillis(),
                    "TKT-LOCAL-" + (cachedTickets.size() + 1),
                    subject,
                    message,
                    category,
                    "Queued",
                    "Within 30 minutes",
                    "Just now"
            );
            cachedTickets.add(0, localTicket);
            callback.onSuccess(localTicket, false);
            return;
        }

        ApiClient.getApiService().submitSupportTicket(new SupportTicketRequest(subject, message, category))
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<SupportTicketDto>> call,
                            @NonNull Response<ApiResponse<SupportTicketDto>> response
                    ) {
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            SupportTicketDto created = response.body().getData();
                            if (created == null) {
                                created = new SupportTicketDto(
                                        System.currentTimeMillis(),
                                        "TKT-" + (1000 + cachedTickets.size() + 1),
                                        subject,
                                        message,
                                        category,
                                        "Open",
                                        "Within 30 minutes",
                                        "Just now"
                                );
                            }
                            cachedTickets.add(0, created);
                            callback.onSuccess(created, true);
                            return;
                        }
                        callback.onError(ApiClient.parseErrorMessage(response, "Failed to submit support ticket."));
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<SupportTicketDto>> call, @NonNull Throwable t) {
                        callback.onError(t.getMessage() != null ? t.getMessage() : "Network error submitting ticket.");
                    }
                });
    }

    public List<SupportTicketDto> getCachedTickets() {
        return Collections.unmodifiableList(cachedTickets);
    }

    // ==================== Fallback Demo Data Builders (when offline / unauthenticated) ====================

    public List<BusinessBranchDto> getFallbackBranches() {
        List<BusinessBranchDto> list = new ArrayList<>();
        list.add(new BusinessBranchDto(
                1L, "Pub Street Branch",
                "Flagship dining & evening tuk-tuk delivery hub.",
                "Pub Street, Siem Reap", "+855 63 960 401", "pubstreet@smarttourism.kh",
                "Maya Chen", 4, "07:00 AM – 11:00 PM", "Open", 4.8, 148, 0, null, false
        ));
        list.add(new BusinessBranchDto(
                2L, "Old Market Branch",
                "Khmer breakfast sets, iced coffee & riverside bookings.",
                "Old Market, Siem Reap", "+855 63 960 402", "oldmarket@smarttourism.kh",
                "Dara Sok", 3, "06:30 AM – 09:30 PM", "Open", 4.9, 112, 0, null, false
        ));
        list.add(new BusinessBranchDto(
                3L, "Wat Bo Branch",
                "Sunrise Angkor tour pickups & hotel concierge coordination.",
                "Wat Bo Rd, Siem Reap", "+855 63 960 403", "watbo@smarttourism.kh",
                "Nary Phan", 2, "06:00 AM – 08:00 PM", "Open", 4.8, 82, 0, null, false
        ));
        list.add(new BusinessBranchDto(
                4L, "Warehouse A",
                "Central packaging & courier fulfillment facility.",
                "Charles de Gaulle Blvd, Siem Reap", "+855 63 960 404", "warehouse@smarttourism.kh",
                "Sam Wilson", 3, "5:00 PM Route", "Dispatch", 0.0, 0, 12, null, true
        ));
        return list;
    }

    public BusinessPayoutsDto getFallbackPayouts(Context context) {
        String currency = getCurrency(context);
        List<BusinessPayoutsDto.SettlementItemDto> items = new ArrayList<>();
        items.add(new BusinessPayoutsDto.SettlementItemDto(
                1L, "Weekly Branch Payout", "Oct 12", "Settled to ABA Business", 3850.0, currency, "Settled"
        ));
        items.add(new BusinessPayoutsDto.SettlementItemDto(
                2L, "Weekly Branch Payout", "Oct 05", "Settled to ABA Business", 4120.0, currency, "Settled"
        ));
        return new BusinessPayoutsDto(
                3850.0,
                "Scheduled for Friday, 10:00 AM",
                currency,
                new BusinessPayoutsDto.SettlementAccountDto(
                        "ABA Business •••• 4829",
                        "4829",
                        "KHQR, Visa & Mastercard enabled",
                        true
                ),
                items
        );
    }

    public BusinessTeamDto getFallbackTeam() {
        List<BusinessTeamDto.StaffMemberDto> staff = new ArrayList<>();
        staff.add(new BusinessTeamDto.StaffMemberDto(
                1L, "Maya Chen", "MC", "Shift Supervisor", "Pub Street Branch",
                "07:00 AM – 03:30 PM", "On Shift", true,
                "Order Confirmation & Branch POS", "+855 12 410 220", "maya@smarttourism.kh"
        ));
        staff.add(new BusinessTeamDto.StaffMemberDto(
                2L, "Sam Wilson", "SW", "Logistics Lead", "Warehouse A",
                "09:00 AM – 06:00 PM", "On Shift", true,
                "Dispatch Queue & Inventory Sync", "+855 12 588 914", "sam@smarttourism.kh"
        ));
        staff.add(new BusinessTeamDto.StaffMemberDto(
                3L, "Dara Sok", "DS", "Front Desk Lead", "Old Market Branch",
                "06:30 AM – 02:30 PM", "On Shift", true,
                "Table Reservations & Guest Check-in", "+855 17 302 885", "dara@smarttourism.kh"
        ));
        staff.add(new BusinessTeamDto.StaffMemberDto(
                4L, "Nary Phan", "NP", "Tour Coordinator", "Wat Bo Branch",
                "05:00 PM – 09:00 PM", "Next: 5 PM", false,
                "Sunrise Tuk-Tuk & Hotel Transfers", "+855 89 774 112", "nary@smarttourism.kh"
        ));
        return new BusinessTeamDto(12, 9, 4, staff);
    }

    // ==================== Existing Reviews, Notifications & Prefs ====================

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
