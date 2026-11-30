package com.bank.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Display formatting only (no business logic). */
final class Format {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);

    private Format() { }

    static String money(double value) {
        return String.format(Locale.US, "BWP %,.2f", value);
    }

    static String date(LocalDate date) {
        return date.format(DATE);
    }

    static String dateTime(LocalDateTime dateTime) {
        return dateTime.format(DATE_TIME);
    }
}
