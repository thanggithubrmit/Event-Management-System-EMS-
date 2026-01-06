package com.group3.ems.view_models.reports;

/**
 * @author group3
 */

import java.time.LocalDate;
import java.util.List;

public record EventAdminMvpReportData(
        LocalDate from,
        LocalDate to,
        Long eventId,
        List<EventAttendanceRow> attendance,
        TicketUsageReport ticketUsage,
        List<RegistrationTrendPoint> trends,
        long totalActiveRegistrations,
        double averageOccupancyPercent,
        LocalDate peakRegistrationDay,
        int peakRegistrationCount
) {
}


