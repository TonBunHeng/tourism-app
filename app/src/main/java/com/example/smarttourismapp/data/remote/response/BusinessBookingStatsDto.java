package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class BusinessBookingStatsDto {
    @SerializedName("total_bookings")
    private int totalBookings;

    @SerializedName("pending_bookings")
    private int pendingBookings;

    @SerializedName("confirmed_bookings")
    private int confirmedBookings;

    @SerializedName("completed_bookings")
    private int completedBookings;

    @SerializedName("cancelled_bookings")
    private int cancelledBookings;

    @SerializedName("upcoming_bookings")
    private int upcomingBookings;

    @SerializedName("total_revenue")
    private double totalRevenue;

    @SerializedName("currency")
    private String currency;

    public int getTotalBookings() {
        return totalBookings;
    }

    public int getPendingBookings() {
        return pendingBookings;
    }

    public int getConfirmedBookings() {
        return confirmedBookings;
    }

    public int getCompletedBookings() {
        return completedBookings;
    }

    public int getCancelledBookings() {
        return cancelledBookings;
    }

    public int getUpcomingBookings() {
        return upcomingBookings;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public String getCurrency() {
        return currency;
    }
}
