package com.groupX.ems.models.filters;

/**
 * @author 13
 */

import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.TicketType;

import java.time.LocalDate;

public record TicketFilter(
        TicketType type,
        TicketStatus status,
        LocalDate fromDate,
        LocalDate toDate
) {
}


