package com.example.smarttourismapp.data.remote.response;

import com.example.smarttourismapp.model.User;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class BusinessProfileData {
    @SerializedName("user")
    private User user;

    @SerializedName("businesses_count")
    private int businessesCount;

    @SerializedName("businesses")
    private List<BusinessItemDto> businesses;

    public User getUser() {
        return user;
    }

    public int getBusinessesCount() {
        return businessesCount;
    }

    public List<BusinessItemDto> getBusinesses() {
        return businesses;
    }

    public static class BusinessItemDto {
        @SerializedName("id")
        private long id;

        @SerializedName("name")
        private String name;

        @SerializedName("description")
        private String description;

        @SerializedName("address")
        private String address;

        @SerializedName("phone")
        private String phone;

        @SerializedName("email")
        private String email;

        @SerializedName("price_range")
        private String priceRange;

        @SerializedName("status")
        private String status;

        @SerializedName("rating")
        private double rating;

        @SerializedName("review_count")
        private int reviewCount;

        @SerializedName("cover_image_url")
        private String coverImageUrl;

        public long getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public String getAddress() {
            return address;
        }

        public String getPhone() {
            return phone;
        }

        public String getEmail() {
            return email;
        }

        public String getPriceRange() {
            return priceRange;
        }

        public String getStatus() {
            return status;
        }

        public double getRating() {
            return rating;
        }

        public int getReviewCount() {
            return reviewCount;
        }

        public String getCoverImageUrl() {
            return coverImageUrl;
        }
    }
}
