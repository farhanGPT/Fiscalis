package com.fiscalis.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * The logged-in user's session.
 * GRASP: Information Expert (knows when it expires and whose data is being worked on).
 */
public class Session {

    /** Idle timeout. Changeable only so the timeout can be demonstrated quickly. */
    private static Duration timeout = Duration.ofMinutes(15);

    private final String sessionId;
    private final String userId;
    private final UserRole role;
    private final String displayName;
    private final LocalDateTime loginTime;
    private String actingClientId;
    private String actingClientName;
    private LocalDateTime lastActivity;

    public Session(String userId, UserRole role, String displayName, LocalDateTime loginTime) {
        this.sessionId = UUID.randomUUID().toString();
        this.userId = userId;
        this.role = role;
        this.displayName = displayName;
        this.loginTime = loginTime;
        this.lastActivity = loginTime;
    }

    public static void setTimeout(Duration newTimeout) {
        timeout = newTimeout;
    }

    public boolean isExpired() {
        return Duration.between(lastActivity, LocalDateTime.now()).compareTo(timeout) > 0;
    }

    public void touch() {
        lastActivity = LocalDateTime.now();
    }

    /** null means the consultant leaves the client and goes back to the firm dashboard. */
    public void switchClient(String clientId) {
        switchClient(clientId, null);
    }

    public void switchClient(String clientId, String clientName) {
        this.actingClientId = clientId;
        this.actingClientName = clientId == null ? null : clientName;
    }

    /** Whose return is being worked on: the open client for a consultant, otherwise the user. */
    public String getEffectiveTaxpayerId() {
        if (role == UserRole.CONSULTANT && actingClientId != null) {
            return actingClientId;
        }
        return userId;
    }

    public boolean isActingForClient() {
        return role == UserRole.CONSULTANT && actingClientId != null;
    }

    public String getSessionId() { return sessionId; }
    public String getUserId() { return userId; }
    public UserRole getRole() { return role; }
    public String getDisplayName() { return displayName; }
    public String getUserName() { return displayName; }
    public LocalDateTime getLoginTime() { return loginTime; }
    public LocalDateTime getLastActivity() { return lastActivity; }
    public String getActingClientId() { return actingClientId; }
    public String getActingClientName() { return actingClientName; }
}
