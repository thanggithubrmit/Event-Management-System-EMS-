package com.group3.ems.utils;

/**
 * Central list of audit action types used across the system.
 *
 * @author group3
 */
public final class AuditActions {

    private AuditActions() {
    }

    // ===== Auth / Security =====
    public static final String LOGIN_SUCCESS = "LOGIN_SUCCESS";
    public static final String LOGIN_FAILED = "LOGIN_FAILED";
    public static final String LOGOUT = "LOGOUT";
    public static final String ACCESS_DENIED = "ACCESS_DENIED";

    // ===== Person =====
    public static final String PERSON_CREATED = "PERSON_CREATED";
    public static final String PERSON_UPDATED = "PERSON_UPDATED";
    public static final String PERSON_DELETED = "PERSON_DELETED";
    public static final String PERSON_ROLE_CHANGED = "PERSON_ROLE_CHANGED";
    public static final String PERSON_STATUS_CHANGED = "PERSON_STATUS_CHANGED";

    // ===== Event =====
    public static final String EVENT_CREATED = "EVENT_CREATED";
    public static final String EVENT_UPDATED = "EVENT_UPDATED";
    public static final String EVENT_DELETED = "EVENT_DELETED";
    public static final String EVENT_STATUS_CHANGED = "EVENT_STATUS_CHANGED";

    // ===== Session =====
    public static final String SESSION_CREATED = "SESSION_CREATED";
    public static final String SESSION_UPDATED = "SESSION_UPDATED";
    public static final String SESSION_DELETED = "SESSION_DELETED";
    public static final String SESSION_STATUS_CHANGED = "SESSION_STATUS_CHANGED";
    public static final String SESSION_BASE_PRICE_UPDATED = "SESSION_BASE_PRICE_UPDATED";

    // ===== Ticket =====
    public static final String TICKET_CREATED = "TICKET_CREATED";
    public static final String TICKET_STATUS_CHANGED = "TICKET_STATUS_CHANGED";
    public static final String TICKET_DELETED = "TICKET_DELETED";

    // ===== Schedule / Registration workflows =====
    public static final String ATTENDEE_REGISTER_SESSION = "ATTENDEE_REGISTER_SESSION";
    public static final String ATTENDEE_CANCEL_REGISTRATION = "ATTENDEE_CANCEL_REGISTRATION";

    // ===== Presenter assignment =====
    public static final String PRESENTER_ASSIGNED_TO_SESSION = "PRESENTER_ASSIGNED_TO_SESSION";
    public static final String PRESENTER_REMOVED_FROM_SESSION = "PRESENTER_REMOVED_FROM_SESSION";

    // ===== Event images =====
    public static final String EVENT_IMAGE_UPLOADED = "EVENT_IMAGE_UPLOADED";
    public static final String EVENT_IMAGE_DELETED = "EVENT_IMAGE_DELETED";
    public static final String EVENT_IMAGE_SET_PRIMARY = "EVENT_IMAGE_SET_PRIMARY";

    // ===== Session materials =====
    public static final String SESSION_MATERIAL_UPLOADED = "SESSION_MATERIAL_UPLOADED";
    public static final String SESSION_MATERIAL_DELETED = "SESSION_MATERIAL_DELETED";

    // ===== Notifications =====
    public static final String NOTIFICATION_CREATED = "NOTIFICATION_CREATED";
    public static final String NOTIFICATION_MARKED_READ = "NOTIFICATION_MARKED_READ";
    public static final String NOTIFICATION_DELETED = "NOTIFICATION_DELETED";

    // ===== Export / Reports =====
    public static final String EXPORT_REPORT = "EXPORT_REPORT";
    public static final String EXPORT_AUDIT_LOG = "EXPORT_AUDIT_LOG";
    public static final String EXPORT_TICKETS = "EXPORT_TICKETS";
    public static final String EXPORT_SCHEDULE = "EXPORT_SCHEDULE";
}


