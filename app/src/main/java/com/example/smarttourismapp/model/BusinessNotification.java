package com.example.smarttourismapp.model;

public class BusinessNotification {
    public static final int TYPE_ORDER = 0;
    public static final int TYPE_REVIEW = 1;
    public static final int TYPE_SYSTEM = 2;

    private final String id;
    private final int type;
    private final String categoryLabel;
    private final String title;
    private final String message;
    private final String timeAgo;
    private final String branch;
    private final String groupLabel;
    private boolean unread;

    public BusinessNotification(
            String id,
            int type,
            String categoryLabel,
            String title,
            String message,
            String timeAgo,
            String branch,
            String groupLabel,
            boolean unread
    ) {
        this.id = id;
        this.type = type;
        this.categoryLabel = categoryLabel;
        this.title = title;
        this.message = message;
        this.timeAgo = timeAgo;
        this.branch = branch;
        this.groupLabel = groupLabel;
        this.unread = unread;
    }

    public String getId() {
        return id;
    }

    public int getType() {
        return type;
    }

    public String getCategoryLabel() {
        return categoryLabel;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getTimeAgo() {
        return timeAgo;
    }

    public String getBranch() {
        return branch;
    }

    public String getGroupLabel() {
        return groupLabel;
    }

    public boolean isUnread() {
        return unread;
    }

    public void setUnread(boolean unread) {
        this.unread = unread;
    }
}
