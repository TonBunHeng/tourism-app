package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

public class ApiResponse<T> {
    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private T data;

    @SerializedName("meta")
    private Meta meta;

    @SerializedName("errors")
    private Map<String, List<String>> errors;

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public Meta getMeta() {
        return meta;
    }

    public Map<String, List<String>> getErrors() {
        return errors;
    }

    public static class Meta {
        @SerializedName("total")
        private int total;

        @SerializedName("per_page")
        private int perPage;

        @SerializedName("current_page")
        private int currentPage;

        @SerializedName("last_page")
        private int lastPage;

        @SerializedName("unread_count")
        private int unreadCount;

        public int getTotal() {
            return total;
        }

        public int getPerPage() {
            return perPage;
        }

        public int getCurrentPage() {
            return currentPage;
        }

        public int getLastPage() {
            return lastPage;
        }

        public int getUnreadCount() {
            return unreadCount;
        }
    }
}
