package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class SupportTicketDto {

    @SerializedName("id")
    private long id;

    @SerializedName("ticket_code")
    private String ticketCode;

    @SerializedName("subject")
    private String subject;

    @SerializedName("message")
    private String message;

    @SerializedName("category")
    private String category;

    @SerializedName("status")
    private String status;

    @SerializedName("response_sla")
    private String responseSla;

    @SerializedName("created_at")
    private String createdAt;

    public SupportTicketDto() {
    }

    public SupportTicketDto(
            long id,
            String ticketCode,
            String subject,
            String message,
            String category,
            String status,
            String responseSla,
            String createdAt
    ) {
        this.id = id;
        this.ticketCode = ticketCode;
        this.subject = subject;
        this.message = message;
        this.category = category;
        this.status = status;
        this.responseSla = responseSla;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getTicketCode() {
        if (ticketCode != null && !ticketCode.trim().isEmpty()) {
            return ticketCode;
        }
        return id > 0 ? "TKT-" + id : "TKT-NEW";
    }

    public String getSubject() {
        return subject;
    }

    public String getMessage() {
        return message;
    }

    public String getCategory() {
        return category;
    }

    public String getStatus() {
        return status != null && !status.isEmpty() ? status : "Open";
    }

    public String getResponseSla() {
        return responseSla != null && !responseSla.isEmpty()
                ? responseSla
                : "Within 30 minutes";
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
