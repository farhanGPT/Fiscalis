package com.fiscalis.domain;

import java.time.LocalDateTime;

/** Link between a consultant and a taxpayer client (created by ClientPortfolioController). */
public class ConsultantClient {

    private final String consultantId;
    private final String clientId;
    private final LocalDateTime linkedAt;

    public ConsultantClient(String consultantId, String clientId, LocalDateTime linkedAt) {
        this.consultantId = consultantId;
        this.clientId = clientId;
        this.linkedAt = linkedAt;
    }

    public String getConsultantId() { return consultantId; }
    public String getClientId() { return clientId; }
    public LocalDateTime getLinkedAt() { return linkedAt; }
}
