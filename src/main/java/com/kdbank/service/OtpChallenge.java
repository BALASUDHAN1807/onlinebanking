package com.kdbank.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * One OTP waiting to be typed. It lives in the server's session memory and never reaches the
 * browser. It works once, for five minutes, and for at most five attempts.
 */
public final class OtpChallenge {
    public enum Result { CORRECT, WRONG, DEAD }

    static final Duration LIFETIME = Duration.ofMinutes(5);
    static final Duration RESEND_GAP = Duration.ofSeconds(30);
    static final int MAX_ATTEMPTS = 5;
    private static final int MAX_SENDS = 4;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int userId;
    private final Clock clock;
    private String code;
    private Instant sentAt;
    private int sends;
    private int attempts;

    public OtpChallenge(int userId, Clock clock) {
        this.userId = userId;
        this.clock = clock;
        renew();
    }

    public int userId() {
        return userId;
    }

    public synchronized String code() {
        return code;
    }

    /** Makes a new code. Attempts are not reset, so asking again gives no extra guesses. */
    public synchronized void resend() {
        if (sends >= MAX_SENDS) {
            throw new BankException("Too many codes requested. Log in again to get a new one.");
        }
        if (clock.instant().isBefore(sentAt.plus(RESEND_GAP))) {
            throw new BankException("Wait 30 seconds before asking for another code.");
        }
        renew();
    }

    public synchronized Result check(String typed) {
        if (code == null || attempts >= MAX_ATTEMPTS || clock.instant().isAfter(sentAt.plus(LIFETIME))) {
            return Result.DEAD;
        }
        attempts++;
        if (code.equals(typed == null ? "" : typed.trim())) {
            code = null;
            return Result.CORRECT;
        }
        return Result.WRONG;
    }

    private void renew() {
        code = String.format("%06d", RANDOM.nextInt(1_000_000));
        sentAt = clock.instant();
        sends++;
    }
}
