package com.groupX.ems.models.filters;

/**
 * @author 13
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


