package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class PlaceDto {
    @SerializedName("id")
    private long id;

    @SerializedName("name")
    private String name;

    @SerializedName("category_id")
    private long categoryId;

    @SerializedName("category_name")
    private String categoryName;

    @SerializedName("province_id")
    private long provinceId;

    @SerializedName("province_name")
    private String provinceName;

    @SerializedName("address")
    private String address;

    @SerializedName("coordinates")
    private String coordinates;

    @SerializedName("latitude")
    private double latitude;

    @SerializedName("longitude")
    private double longitude;

    @SerializedName("description")
    private String description;

    @SerializedName("best_time")
    private String bestTime;

    @SerializedName("duration")
    private String duration;

    @SerializedName("price")
    private String price;

    @SerializedName("rating")
    private double rating;

    @SerializedName("reviews_count")
    private int reviewsCount;

    @SerializedName("visitors_count")
    private long visitorsCount;

    @SerializedName("image_url")
    private String imageUrl;

    /** Every picture the admin added, cover first. Older API versions omit it. */
    @SerializedName("images")
    private List<String> images;

    @SerializedName("is_featured")
    private boolean isFeatured;

    @SerializedName("status")
    private String status;

    @SerializedName("category_detail")
    private CategoryDto categoryDetail;

    @SerializedName("province_detail")
    private ProvinceDto provinceDetail;

    @SerializedName("gallery")
    private List<GalleryItem> gallery;

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public long getProvinceId() {
        return provinceId;
    }

    public String getProvinceName() {
        return provinceName;
    }

    public String getAddress() {
        return address;
    }

    public String getCoordinates() {
        return coordinates;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getDescription() {
        return description;
    }

    public String getBestTime() {
        return bestTime;
    }

    public String getDuration() {
        return duration;
    }

    public String getPrice() {
        return price;
    }

    public double getRating() {
        return rating;
    }

    public int getReviewsCount() {
        return reviewsCount;
    }

    public long getVisitorsCount() {
        return visitorsCount;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public List<String> getImages() {
        return images;
    }

    public boolean isFeatured() {
        return isFeatured;
    }

    public String getStatus() {
        return status;
    }

    public CategoryDto getCategoryDetail() {
        return categoryDetail;
    }

    public ProvinceDto getProvinceDetail() {
        return provinceDetail;
    }

    public List<GalleryItem> getGallery() {
        return gallery;
    }

    public static class GalleryItem {
        @SerializedName("id")
        private long id;

        @SerializedName("title")
        private String title;

        @SerializedName("type")
        private String type;

        @SerializedName("url")
        private String url;

        @SerializedName("media_url")
        private String mediaUrl;

        public long getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public String getType() {
            return type;
        }

        public String getUrl() {
            return url != null && !url.isEmpty() ? url : mediaUrl;
        }
    }
}
