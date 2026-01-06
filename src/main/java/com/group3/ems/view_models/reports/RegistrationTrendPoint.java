package com.group3.ems.view_models.reports;

/**
 * @author group3
 */

import java.time.LocalDate;

public record RegistrationTrendPoint(
        LocalDate day,
        int registrations
) {
}


