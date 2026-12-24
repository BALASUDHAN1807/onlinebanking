package com.kdbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.kdbank.service.OtpChallenge.Result;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class OtpChallengeTest {
    private final TestClock clock = new TestClock();
    private final OtpChallenge otp = new OtpChallenge(1, clock);

    private String wrong() {
        return otp.code().equals("000000") ? "000001" : "000000";
    }

    @Test
    void worksOnce() {
        String code = otp.code();
        assertEquals(Result.CORRECT, otp.check(code, clock));
        assertEquals(Result.DEAD, otp.check(code, clock));
    }

    @Test
    void expiresAfterFiveMinutes() {
        clock.advance(Duration.ofMinutes(5).plusSeconds(1));
        assertEquals(Result.DEAD, otp.check(otp.code(), clock));
    }

    @Test
    void diesAfterFiveWrongTries() {
        for (int i = 0; i < 5; i++) assertEquals(Result.WRONG, otp.check(wrong(), clock));
        assertEquals(Result.DEAD, otp.check(otp.code(), clock));
    }

    @Test
    void askingAgainGivesNoExtraTries() {
        for (int i = 0; i < 4; i++) otp.check(wrong(), clock);
        clock.advance(Duration.ofMinutes(1));
        otp.resend(clock);
        assertEquals(Result.WRONG, otp.check(wrong(), clock));
        assertEquals(Result.DEAD, otp.check(otp.code(), clock));
    }

    @Test
    void resendingIsLimited() {
        assertThrows(BankException.class, () -> otp.resend(clock));
        for (int i = 0; i < 3; i++) {
            clock.advance(Duration.ofSeconds(31));
            otp.resend(clock);
        }
        clock.advance(Duration.ofSeconds(31));
        assertThrows(BankException.class, () -> otp.resend(clock));
    }

    @Test
    void nonsenseIsJustWrong() {
        assertEquals(Result.WRONG, otp.check("abc", clock));
        assertEquals(Result.WRONG, otp.check(null, clock));
    }
}
