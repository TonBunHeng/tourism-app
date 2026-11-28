package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class BusinessReportDto {
    @SerializedName("summary")
    private Summary summary;

    @SerializedName("customer_insights")
    private CustomerInsights customerInsights;

    @SerializedName("ratings_breakdown")
    private RatingsBreakdown ratingsBreakdown;

    public Summary getSummary() {
        return summary;
    }

    public CustomerInsights getCustomerInsights() {
        return customerInsights;
    }

    public RatingsBreakdown getRatingsBreakdown() {
        return ratingsBreakdown;
    }

    public static class Summary {
        @SerializedName("total_revenue")
        private double totalRevenue;

        @SerializedName("completed_revenue")
        private double completedRevenue;

        @SerializedName("total_bookings")
        private int totalBookings;

        @SerializedName("pending_bookings")
        private int pendingBookings;

        @SerializedName("total_guests")
        private int totalGuests;

        @SerializedName("currency")
        private String currency;

        public double getTotalRevenue() {
            return totalRevenue;
        }

        public double getCompletedRevenue() {
            return completedRevenue;
        }

        public int getTotalBookings() {
            return totalBookings;
        }

        public int getPendingBookings() {
            return pendingBookings;
        }

        public int getTotalGuests() {
            return totalGuests;
        }

        public String getCurrency() {
            return currency;
        }
    }

    public static class CustomerInsights {
        @SerializedName("total_unique_customers")
        private int totalUniqueCustomers;

        @SerializedName("repeat_customers")
        private int repeatCustomers;

        public int getTotalUniqueCustomers() {
            return totalUniqueCustomers;
        }

        public int getRepeatCustomers() {
            return repeatCustomers;
        }
    }

    public static class RatingsBreakdown {
        @SerializedName("average_rating")
        private double averageRating;

        @SerializedName("total_reviews")
        private int totalReviews;

        @SerializedName("replied_reviews")
        private int repliedReviews;

        public double getAverageRating() {
            return averageRating;
        }

        public int getTotalReviews() {
            return totalReviews;
        }

        public int getRepliedReviews() {
            return repliedReviews;
        }
    }
}
