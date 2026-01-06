package com.group3.ems.utils;

/**
 * Helper methods to build consistent details maps for audit logging.
 *
 * NOTE: This is NOT a domain model. It is a lightweight helper to standardize JSONB structures.
 *
 * @author group3
 */

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AuditDetailsBuilder {

    private AuditDetailsBuilder() {
    }

    public static Map<String, Object> forUpdate(List<String> changedFields,
                                                Map<String, Object> before,
                                                Map<String, Object> after,
                                                String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("changedFields", changedFields != null ? changedFields : List.of());
        m.put("before", before != null ? before : Map.of());
        m.put("after", after != null ? after : Map.of());
        if (reason != null && !reason.trim().isEmpty()) {
            m.put("reason", reason.trim());
        }
        return m;
    }

    public static Map<String, Object> forRegistration(long attendeeId,
                                                      long sessionId,
                                                      long ticketId,
                                                      String ticketType,
                                                      BigDecimal price) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("attendeeId", attendeeId);
        m.put("sessionId", sessionId);
        m.put("ticketId", ticketId);
        m.put("ticketType", ticketType != null ? ticketType : "");
        m.put("price", normalizeMoney(price));
        return m;
    }

    public static Map<String, Object> forLoginFailed(String username, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", username != null ? username : "");
        m.put("reason", reason != null ? reason : "UNKNOWN");
        return m;
    }

    public static Map<String, Object> forExport(String reportType, Map<String, Object> filters, int rowCount) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reportType", reportType != null ? reportType : "");
        m.put("filters", filters != null ? filters : Map.of());
        m.put("rowCount", rowCount);
        return m;
    }

    public static Map<String, Object> simpleAfter(Map<String, Object> after) {
        return forUpdate(List.of(), Map.of(), after != null ? after : Map.of(), null);
    }

    public static Map<String, Object> simpleBefore(Map<String, Object> before) {
        return forUpdate(List.of(), before != null ? before : Map.of(), Map.of(), null);
    }

    private static String normalizeMoney(BigDecimal v) {
        BigDecimal bd = v != null ? v : BigDecimal.ZERO;
        if (bd.compareTo(BigDecimal.ZERO) < 0) bd = BigDecimal.ZERO;
        return bd.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}


