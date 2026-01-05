package com.group3.ems.models.filters;

/**
 * @author group3
 */

import java.time.LocalDate;

public record EventFilter(
        String eventType,
        LocalDate startDate,
        LocalDate endDate,
        String location,
        boolean onlyAvailable,
        String searchText
) {
}


