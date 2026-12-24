package com.kdbank.service;

import java.io.Serializable;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;

/**
 * One OTP waiting to be typed. It is kept in the server-side session and never reaches the browser.
 * It works once, for five minutes, and for at most five attempts. It holds only plain values,
 * because on a cloud host the session is stored in the database between requests.
 */
public final class OtpChallenge implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Result { CORRECT, WRONG, DEAD }

    static final Duration LIFETIME = Duration.ofMinutes(5);
    static final Duration RESEND_GAP = Duration.ofSeconds(30);
    static final int MAX_ATTEMPTS = 5;
    private static final int MAX_SENDS = 4;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int userId;
    private String code;
    private long sentAt;
    private int sends;
    private int attempts;

    public OtpChallenge(int userId, Clock clock) {
        this.userId = userId;
        renew(clock);
    }

    public int userId() {
        return userId;
    }

    public synchronized String code() {
        return code;
    }

    /** Makes a new code. Attempts are not reset, so asking again gives no extra guesses. */
    public synchronized void resend(Clock clock) {
        if (sends >= MAX_SENDS) {
            throw new BankException("Too many codes requested. Log in again to get a new one.");
        }
        if (clock.millis() < sentAt + RESEND_GAP.toMillis()) {
            throw new BankException("Wait 30 seconds before asking for another code.");
        }
        renew(clock);
    }

    public synchronized Result check(String typed, Clock clock) {
        if (code == null || attempts >= MAX_ATTEMPTS || clock.millis() > sentAt + LIFETIME.toMillis()) {
            return Result.DEAD;
        }
        attempts++;
        if (code.equals(typed == null ? "" : typed.trim())) {
            code = null;
            return Result.CORRECT;
        }
        return Result.WRONG;
    }

    private void renew(Clock clock) {
        code = String.format("%06d", RANDOM.nextInt(1_000_000));
        sentAt = clock.millis();
        sends++;
    }
}
