package com.kumitate.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.stream.Collectors;

/** Cabinet Office's published holiday and statutory holiday dates. */
public final class JapaneseHolidays {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu/M/d");
    private static final Set<LocalDate> DATES = load();

    private JapaneseHolidays() {}

    public static Set<LocalDate> dates() {
        return DATES;
    }

    private static Set<LocalDate> load() {
        try (var stream = JapaneseHolidays.class.getResourceAsStream("/japanese-holidays.csv")) {
            if (stream == null) throw new IllegalStateException("Holiday data is missing");
            try (var reader = new BufferedReader(new InputStreamReader(stream, Charset.forName("windows-31j")))) {
                return reader.lines().skip(1)
                        .map(line -> LocalDate.parse(line.split(",", 2)[0], DATE))
                        .collect(Collectors.toUnmodifiableSet());
            }
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Cannot read holiday data", ex);
        }
    }
}
