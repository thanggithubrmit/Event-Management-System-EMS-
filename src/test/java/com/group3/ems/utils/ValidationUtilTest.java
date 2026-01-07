package com.group3.ems.utils;

/**
 * @author group3
 */
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class ValidationUtilTest {

    @Test
    void username_validation_accepts_valid_usernames() {
        assertTrue(ValidationUtil.isValidUsername("abc"));
        assertTrue(ValidationUtil.isValidUsername("user_name"));
        assertTrue(ValidationUtil.isValidUsername("USER_123"));
        assertTrue(ValidationUtil.isValidUsername("a_b_c_1"));
    }

    @Test
    void username_validation_rejects_invalid_usernames() {
        assertFalse(ValidationUtil.isValidUsername(null));
        assertFalse(ValidationUtil.isValidUsername(""));
        assertFalse(ValidationUtil.isValidUsername("ab")); // too short
        assertFalse(ValidationUtil.isValidUsername("user-name")); // hyphen not allowed
        assertFalse(ValidationUtil.isValidUsername("user name")); // spaces not allowed
        assertFalse(ValidationUtil.isValidUsername("user@name")); // symbols not allowed
        assertFalse(ValidationUtil.isValidUsername("a".repeat(51))); // too long
    }

    @Test
    void phone_validation_accepts_common_formats() {
        assertTrue(ValidationUtil.isValidPhone("+61 412 345 678"));
        assertTrue(ValidationUtil.isValidPhone("(02) 1234 5678"));
        assertTrue(ValidationUtil.isValidPhone("0412 345 678"));
        assertTrue(ValidationUtil.isValidPhone("12345678"));
    }

    @Test
    void phone_validation_rejects_invalid_values() {
        assertFalse(ValidationUtil.isValidPhone(null));
        assertFalse(ValidationUtil.isValidPhone(""));
        assertFalse(ValidationUtil.isValidPhone("123")); // too short / too few digits
        assertFalse(ValidationUtil.isValidPhone("abcdefghi")); // no digits
        assertFalse(ValidationUtil.isValidPhone("++++----")); // no digits
        assertFalse(ValidationUtil.isValidPhone("123456789012345678901")); // too long overall
    }

    @Test
    void require_date_range_allows_null_end_date_and_requires_end_not_before_start() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        assertDoesNotThrow(() -> ValidationUtil.requireDateRange("startDate", start, "endDate", null));
        assertDoesNotThrow(() -> ValidationUtil.requireDateRange("startDate", start, "endDate", start));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ValidationUtil.requireDateRange("startDate", start, "endDate", start.minusDays(1)));
        assertTrue(ex.getMessage().contains("Validation failed"));
    }

    @Test
    void require_date_time_range_requires_end_strictly_after_start() {
        LocalDateTime st = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime en = LocalDateTime.of(2026, 1, 1, 10, 1);
        assertDoesNotThrow(() -> ValidationUtil.requireDateTimeRange(st, en));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireDateTimeRange(st, st));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireDateTimeRange(st, st.minusMinutes(1)));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireDateTimeRange(null, en));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireDateTimeRange(st, null));
    }

    @Test
    void require_min_checks_capacity_and_money() {
        assertEquals(0, ValidationUtil.requireMin("eventCapacity", 0, 0));
        assertEquals(1, ValidationUtil.requireMin("sessionCapacity", 1, 1));
        assertEquals(new BigDecimal("0.00"), ValidationUtil.requireMin("basePrice", new BigDecimal("0.00"), BigDecimal.ZERO));

        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireMin("sessionCapacity", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireMin("basePrice", new BigDecimal("-0.01"), BigDecimal.ZERO));
    }
}


