package com.kdbank.util;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

/** Functions the pages call through kdbank.tld. */
public final class Format {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private Format() { }

    public static String money(BigDecimal value) {
        return "\u20B9" + Money.format(value);
    }

    public static String date(LocalDateTime when) {
        return DATE.format(when);
    }

    public static String dateTime(LocalDateTime when) {
        return DATE.format(when) + ", " + TIME.format(when);
    }

    /** 501234567890 becomes 5012 3456 7890 */
    public static String accountNumber(String number) {
        return number.replaceAll("(.{4})(?=.)", "$1 ");
    }

    /** ADMIN_UNLOCK becomes "Admin unlock" */
    public static String words(String code) {
        String lower = code.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    public static int year() {
        return Year.now().getValue();
    }

    public static String newRequestId() {
        return UUID.randomUUID().toString();
    }
}
