package com.kdbank.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.regex.Pattern;

public final class Money {
    private static final Pattern AMOUNT = Pattern.compile("[0-9]{1,9}(\\.[0-9]{1,2})?");

    private Money() { }

    /**
     * Reads an amount typed by a person. Only plain positive rupees with up to two decimals
     * pass, so "-500", "1e9", "0" and "abc" all come back empty.
     */
    public static Optional<BigDecimal> parse(String text) {
        if (text == null) return Optional.empty();
        String clean = text.trim().replace(",", "");
        if (!AMOUNT.matcher(clean).matches()) return Optional.empty();
        BigDecimal value = new BigDecimal(clean).setScale(2, RoundingMode.UNNECESSARY);
        return value.signum() > 0 ? Optional.of(value) : Optional.empty();
    }

    /** Indian digit grouping: 1234567.5 becomes 12,34,567.50 */
    public static String format(BigDecimal value) {
        String plain = value.abs().setScale(2, RoundingMode.HALF_UP).toPlainString();
        String rupees = plain.substring(0, plain.length() - 3);
        StringBuilder out = new StringBuilder(plain.substring(plain.length() - 3));
        int end = rupees.length();
        int size = 3;
        while (end > size) {
            out.insert(0, rupees.substring(end - size, end)).insert(0, ',');
            end -= size;
            size = 2;
        }
        out.insert(0, rupees.substring(0, end));
        return value.signum() < 0 ? "-" + out : out.toString();
    }
}
