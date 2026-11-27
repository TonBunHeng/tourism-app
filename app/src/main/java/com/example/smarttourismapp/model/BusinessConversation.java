package com.example.smarttourismapp.model;

public class BusinessConversation {
    private final String id;
    private final String initials;
    private final String senderName;
    private final String lastMessage;
    private final String timeLabel;
    private final int unreadCount;
    private final boolean online;
    private final boolean staff;
    private final boolean softBlueAvatar;

    public BusinessConversation(
            String id,
            String initials,
            String senderName,
            String lastMessage,
            String timeLabel,
            int unreadCount,
            boolean online,
            boolean staff,
            boolean softBlueAvatar
    ) {
        this.id = id;
        this.initials = initials;
        this.senderName = senderName;
        this.lastMessage = lastMessage;
        this.timeLabel = timeLabel;
        this.unreadCount = unreadCount;
        this.online = online;
        this.staff = staff;
        this.softBlueAvatar = softBlueAvatar;
    }

    public String getId() {
        return id;
    }

    public String getInitials() {
        return initials;
    }

    public String getSenderName() {
        return senderName;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public String getTimeLabel() {
        return timeLabel;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public boolean isOnline() {
        return online;
    }

    public boolean isStaff() {
        return staff;
    }

    public boolean isSoftBlueAvatar() {
        return softBlueAvatar;
    }
}
