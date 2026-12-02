package com.kumitate.service;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JapaneseHolidaysTest {
    @Test void publishedDatesIncludeSubstituteAndCitizensHolidays() {
        var dates = JapaneseHolidays.dates();
        assertTrue(dates.contains(LocalDate.of(2026, 5, 6)));
        assertTrue(dates.contains(LocalDate.of(2026, 9, 22)));
        assertTrue(dates.contains(LocalDate.of(2027, 1, 11)));
        assertFalse(dates.contains(LocalDate.of(2026, 9, 24)));
    }
}
