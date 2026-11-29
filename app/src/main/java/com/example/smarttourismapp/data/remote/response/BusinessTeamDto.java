package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class BusinessTeamDto {

    @SerializedName("total_staff")
    private int totalStaff;

    @SerializedName("on_shift_count")
    private int onShiftCount;

    @SerializedName("locations_count")
    private int locationsCount;

    @SerializedName("staff")
    private List<StaffMemberDto> staff;

    @SerializedName("members")
    private List<StaffMemberDto> members;

    public BusinessTeamDto() {
    }

    public BusinessTeamDto(int totalStaff, int onShiftCount, int locationsCount, List<StaffMemberDto> staff) {
        this.totalStaff = totalStaff;
        this.onShiftCount = onShiftCount;
        this.locationsCount = locationsCount;
        this.staff = staff;
    }

    public int getTotalStaff() {
        if (totalStaff > 0) {
            return totalStaff;
        }
        List<StaffMemberDto> list = getStaff();
        return list != null ? list.size() : 0;
    }

    public int getOnShiftCount() {
        if (onShiftCount > 0) {
            return onShiftCount;
        }
        List<StaffMemberDto> list = getStaff();
        if (list == null) {
            return 0;
        }
        int count = 0;
        for (StaffMemberDto m : list) {
            if (m.isOnShift() || "active".equalsIgnoreCase(m.getStatus())
                    || "on shift".equalsIgnoreCase(m.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int getLocationsCount() {
        if (locationsCount > 0) {
            return locationsCount;
        }
        List<StaffMemberDto> list = getStaff();
        if (list == null || list.isEmpty()) {
            return 0;
        }
        java.util.Set<String> branches = new java.util.HashSet<>();
        for (StaffMemberDto m : list) {
            if (m.getBranchName() != null && !m.getBranchName().trim().isEmpty()) {
                branches.add(m.getBranchName().trim());
            }
        }
        return branches.isEmpty() ? 1 : branches.size();
    }

    public List<StaffMemberDto> getStaff() {
        return staff != null ? staff : members;
    }

    public static class StaffMemberDto {
        @SerializedName("id")
        private long id;

        @SerializedName("name")
        private String name;

        @SerializedName("initials")
        private String initials;

        @SerializedName(value = "role", alternate = {"position", "title"})
        private String role;

        @SerializedName(value = "branch_name", alternate = {"branch", "business_name"})
        private String branchName;

        @SerializedName("shift_time")
        private String shiftTime;

        @SerializedName("status")
        private String status;

        @SerializedName(value = "is_on_shift", alternate = {"on_shift", "is_active", "active"})
        private boolean isOnShift;

        @SerializedName("permissions")
        private String permissions;

        @SerializedName("phone")
        private String phone;

        @SerializedName("email")
        private String email;

        @SerializedName("avatar_url")
        private String avatarUrl;

        public StaffMemberDto() {
        }

        public StaffMemberDto(
                long id,
                String name,
                String initials,
                String role,
                String branchName,
                String shiftTime,
                String status,
                boolean isOnShift,
                String permissions,
                String phone,
                String email
        ) {
            this.id = id;
            this.name = name;
            this.initials = initials;
            this.role = role;
            this.branchName = branchName;
            this.shiftTime = shiftTime;
            this.status = status;
            this.isOnShift = isOnShift;
            this.permissions = permissions;
            this.phone = phone;
            this.email = email;
        }

        public long getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getInitials() {
            if (initials != null && !initials.trim().isEmpty()) {
                return initials.trim();
            }
            if (name == null || name.trim().isEmpty()) {
                return "ST";
            }
            String[] parts = name.trim().split("\\s+");
            if (parts.length >= 2) {
                return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
            }
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }

        public String getRole() {
            return role;
        }

        public String getBranchName() {
            return branchName;
        }

        public String getShiftTime() {
            return shiftTime;
        }

        public String getStatus() {
            return status;
        }

        public boolean isOnShift() {
            return isOnShift;
        }

        public String getPermissions() {
            return permissions;
        }

        public String getPhone() {
            return phone;
        }

        public String getEmail() {
            return email;
        }

        public String getAvatarUrl() {
            return avatarUrl;
        }
    }
}
