package com.fiscalis.domain;

import java.time.LocalDateTime;

/** One audit flag raised by an officer. Rows are never updated or deleted. */
public class AuditLog {

    private final String logId;
    private final String returnId;
    private final String officerId;
    private final String reason;
    private final String lineItem;
    private final LocalDateTime loggedAt;

    public AuditLog(String logId, String returnId, String officerId, String reason,
                    String lineItem, LocalDateTime loggedAt) {
        this.logId = logId;
        this.returnId = returnId;
        this.officerId = officerId;
        this.reason = reason;
        this.lineItem = lineItem;
        this.loggedAt = loggedAt;
    }

    public String getLogId() { return logId; }
    public String getReturnId() { return returnId; }
    public String getOfficerId() { return officerId; }
    public String getReason() { return reason; }
    public String getLineItem() { return lineItem; }
    public LocalDateTime getLoggedAt() { return loggedAt; }
}
