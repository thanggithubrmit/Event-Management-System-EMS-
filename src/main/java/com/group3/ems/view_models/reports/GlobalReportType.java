package com.group3.ems.view_models.reports;

/**
 * @author group3
 */
public enum GlobalReportType {
    SYSTEM_OVERVIEW_SUMMARY("System Overview Summary"),
    EVENT_PERFORMANCE("Event Performance"),
    TICKET_DISTRIBUTION("Ticket Distribution"),
    USER_ANALYTICS("User Analytics"),
    AUDIT_SUMMARY("System Activity (Audit Summary)");

    private final String displayName;

    GlobalReportType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}


