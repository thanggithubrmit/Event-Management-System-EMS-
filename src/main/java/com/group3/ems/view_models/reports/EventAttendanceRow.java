package com.group3.ems.view_models.reports;

/**
 * @author group3
 */

public record EventAttendanceRow(
        long eventId,
        String eventName,
        long attendeeCount,
        long capacityTotal,
        double occupancyPercent
) {
}


