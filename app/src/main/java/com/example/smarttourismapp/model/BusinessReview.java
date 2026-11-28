package com.example.smarttourismapp.model;

public class BusinessReview {
    private final String id;
    private final String initials;
    private final String authorName;
    private final String timeAgo;
    private final String rating;
    private final String branchName;
    private final boolean complaint;
    private final String issueCategory;
    private final String quote;
    private String ownerReply;

    public BusinessReview(
            String id,
            String initials,
            String authorName,
            String timeAgo,
            String rating,
            String branchName,
            boolean complaint,
            String issueCategory,
            String quote
    ) {
        this(id, initials, authorName, timeAgo, rating, branchName, complaint, issueCategory, quote, "");
    }

    public BusinessReview(
            String id,
            String initials,
            String authorName,
            String timeAgo,
            String rating,
            String branchName,
            boolean complaint,
            String issueCategory,
            String quote,
            String ownerReply
    ) {
        this.id = id;
        this.initials = initials;
        this.authorName = authorName;
        this.timeAgo = timeAgo;
        this.rating = rating;
        this.branchName = branchName;
        this.complaint = complaint;
        this.issueCategory = issueCategory;
        this.quote = quote;
        this.ownerReply = ownerReply == null ? "" : ownerReply;
    }

    public String getId() {
        return id;
    }

    public String getInitials() {
        return initials;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getTimeAgo() {
        return timeAgo;
    }

    public String getRating() {
        return rating;
    }

    public String getBranchName() {
        return branchName;
    }

    public boolean isComplaint() {
        return complaint;
    }

    public String getIssueCategory() {
        return issueCategory;
    }

    public String getQuote() {
        return quote;
    }

    public String getOwnerReply() {
        return ownerReply;
    }

    public void setOwnerReply(String ownerReply) {
        this.ownerReply = ownerReply == null ? "" : ownerReply;
    }

    public boolean hasOwnerReply() {
        return ownerReply != null && !ownerReply.trim().isEmpty();
    }
}
