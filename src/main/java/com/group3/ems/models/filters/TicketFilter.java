package com.group3.ems.models.filters;

/**
 * @author group3
 */

import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;

import java.time.LocalDate;

public record TicketFilter(
        TicketType type,
        TicketStatus status,
        LocalDate fromDate,
        LocalDate toDate
) {
}


