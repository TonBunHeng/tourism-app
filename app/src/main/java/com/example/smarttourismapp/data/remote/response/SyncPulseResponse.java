package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class SyncPulseResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("timestamp")
    private long timestamp;

    @SerializedName("unread_notifications")
    private int unreadNotifications;

    @SerializedName("latest_booking_id")
    private Long latestBookingId;

    @SerializedName("latest_review_id")
    private Long latestReviewId;

    @SerializedName("latest_business_id")
    private Long latestBusinessId;

    @SerializedName("stamps")
    private Stamps stamps;

    public boolean isSuccess() {
        return success;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public int getUnreadNotifications() {
        return unreadNotifications;
    }

    public Long getLatestBookingId() {
        return latestBookingId;
    }

    public Long getLatestReviewId() {
        return latestReviewId;
    }

    public Long getLatestBusinessId() {
        return latestBusinessId;
    }

    public Stamps getStamps() {
        return stamps;
    }

    public static class Stamps {
        @SerializedName("places")
        private String places;

        @SerializedName("categories")
        private String categories;

        @SerializedName("provinces")
        private String provinces;

        @SerializedName("businesses")
        private String businesses;

        @SerializedName("notifications")
        private String notifications;

        @SerializedName("favorites")
        private String favorites;

        @SerializedName("reviews")
        private String reviews;

        @SerializedName("user_self")
        private String userSelf;

        @SerializedName("owner_bookings")
        private String ownerBookings;

        @SerializedName("payouts")
        private String payouts;

        public String getPlaces() {
            return places;
        }

        public String getCategories() {
            return categories;
        }

        public String getProvinces() {
            return provinces;
        }

        public String getBusinesses() {
            return businesses;
        }

        public String getNotifications() {
            return notifications;
        }

        public String getFavorites() {
            return favorites;
        }

        public String getReviews() {
            return reviews;
        }

        public String getUserSelf() {
            return userSelf;
        }

        public String getOwnerBookings() {
            return ownerBookings;
        }

        public String getPayouts() {
            return payouts;
        }
    }
}
