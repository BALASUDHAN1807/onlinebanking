package com.kdbank.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class UtilTest {
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "abc", "-500", "+5", "0", "0.00", "1e9", "1.234", ".5", "5.", "NaN", "9999999999"})
    void badAmountsAreRefused(String text) {
        assertTrue(Money.parse(text).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"500,500.00", "0.01,0.01", "' 1,00,000.5 ',100000.50"})
    void goodAmountsAreRead(String text, BigDecimal expected) {
        assertEquals(expected, Money.parse(text).orElseThrow());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"0|0.00", "999.9|999.90", "1000|1,000.00", "100000|1,00,000.00",
        "1234567.5|12,34,567.50", "123456789|12,34,56,789.00", "-50000|-50,000.00"})
    void amountsUseIndianGrouping(BigDecimal value, String expected) {
        assertEquals(expected, Money.format(value));
    }

    @Test
    void accountNumbersCatchAnySingleWrongDigit() {
        String number = AccountNumbers.generate("SAVINGS");
        assertTrue(AccountNumbers.isValid(number));
        for (int i = 0; i < 12; i++) {
            char wrong = (char) ('0' + (number.charAt(i) - '0' + 1) % 10);
            assertFalse(AccountNumbers.isValid(number.substring(0, i) + wrong + number.substring(i + 1)));
        }
        assertFalse(AccountNumbers.isValid(null));
        assertFalse(AccountNumbers.isValid("50123"));
    }

    @Test
    void typedTextCannotHideOrReverseItself() {
        assertEquals("Asha K", Text.oneLine("  Asha\u0000\n K\u202E "));
        assertEquals("\u0B95\u0BCD\u200C\u0BB7", Text.oneLine("\u0B95\u0BCD\u200C\u0BB7"));
        assertEquals("", Text.oneLine(null));
    }

    @Test
    void passwordsAreSaltedAndChecked() {
        String one = Passwords.hash("correct horse");
        assertNotEquals(one, Passwords.hash("correct horse"));
        assertTrue(Passwords.matches("correct horse", one));
        assertFalse(Passwords.matches("Correct horse", one));
        assertFalse(Passwords.matches("anything", "not a hash"));
        assertFalse(Passwords.matches("anything", "pbkdf2$many$!!$??"));
    }
}
