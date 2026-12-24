package com.kdbank.util;

import java.security.SecureRandom;

/** 12-digit account numbers whose last digit is a Luhn check digit, so one mistyped digit is caught. */
public final class AccountNumbers {
    private static final SecureRandom RANDOM = new SecureRandom();

    private AccountNumbers() { }

    public static String generate(String type) {
        StringBuilder digits = new StringBuilder("SAVINGS".equals(type) ? "50" : "60");
        while (digits.length() < 11) digits.append(RANDOM.nextInt(10));
        return digits.toString() + checkDigit(digits.toString());
    }

    public static boolean isValid(String number) {
        return number != null && number.matches("[0-9]{12}")
                && checkDigit(number.substring(0, 11)) == number.charAt(11) - '0';
    }

    private static int checkDigit(String body) {
        int sum = 0;
        boolean twice = true;
        for (int i = body.length() - 1; i >= 0; i--) {
            int d = body.charAt(i) - '0';
            if (twice) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            twice = !twice;
        }
        return (10 - sum % 10) % 10;
    }
}
