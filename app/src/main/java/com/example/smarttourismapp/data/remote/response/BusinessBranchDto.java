package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class BusinessBranchDto {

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

    @SerializedName("manager_name")
    private String managerName;

    @SerializedName("staff_count")
    private int staffCount;

    @SerializedName("operating_hours")
    private String operatingHours;

    @SerializedName("status")
    private String status;

    @SerializedName("price_range")
    private String priceRange;

    @SerializedName("rating")
    private double rating;

    @SerializedName("review_count")
    private int reviewCount;

    @SerializedName("pending_queue_count")
    private int pendingQueueCount;

    @SerializedName("cover_image_url")
    private String coverImageUrl;

    @SerializedName("is_warehouse")
    private boolean isWarehouse;

    public BusinessBranchDto() {
    }

    public BusinessBranchDto(
            long id,
            String name,
            String description,
            String address,
            String phone,
            String email,
            String managerName,
            int staffCount,
            String operatingHours,
            String status,
            double rating,
            int reviewCount,
            int pendingQueueCount,
            String coverImageUrl,
            boolean isWarehouse
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.managerName = managerName;
        this.staffCount = staffCount;
        this.operatingHours = operatingHours;
        this.status = status;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.pendingQueueCount = pendingQueueCount;
        this.coverImageUrl = coverImageUrl;
        this.isWarehouse = isWarehouse;
    }

    public static BusinessBranchDto fromBusinessItem(BusinessProfileData.BusinessItemDto item) {
        BusinessBranchDto dto = new BusinessBranchDto();
        dto.id = item.getId();
        dto.name = item.getName();
        dto.description = item.getDescription();
        dto.address = item.getAddress();
        dto.phone = item.getPhone();
        dto.email = item.getEmail();
        dto.priceRange = item.getPriceRange();
        dto.status = item.getStatus() != null ? item.getStatus() : "Open";
        dto.rating = item.getRating();
        dto.reviewCount = item.getReviewCount();
        dto.coverImageUrl = item.getCoverImageUrl();
        return dto;
    }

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

    public String getManagerName() {
        return managerName;
    }

    public int getStaffCount() {
        return staffCount;
    }

    public String getOperatingHours() {
        return operatingHours;
    }

    public String getStatus() {
        return status;
    }

    public String getPriceRange() {
        return priceRange;
    }

    public double getRating() {
        return rating;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public int getPendingQueueCount() {
        return pendingQueueCount;
    }

    public String getCoverImageUrl() {
        return coverImageUrl;
    }

    public void setCoverImageUrl(String coverImageUrl) {
        this.coverImageUrl = coverImageUrl;
    }

    public boolean isWarehouse() {
        return isWarehouse || (name != null && name.toLowerCase().contains("warehouse"));
    }
}
