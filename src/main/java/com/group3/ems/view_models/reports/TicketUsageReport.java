package com.group3.ems.view_models.reports;

/**
 * @author group3
 */

import java.util.List;

public record TicketUsageReport(
        List<TicketStatusRow> byStatus,
        List<TicketTypeRow> byType,
        long totalTickets
) {
}


