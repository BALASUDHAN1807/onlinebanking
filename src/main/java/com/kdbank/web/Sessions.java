package com.kdbank.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.util.Base64;

/** Names and rules for what is kept in the HTTP session. */
public final class Sessions {
    public static final String USER_ID = "userId";
    public static final String VERSION = "sessionVersion";
    public static final String OTP = "otpChallenge";
    public static final String CSRF = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Sessions() { }

    public static String csrfToken(HttpSession session) {
        synchronized (session) {
            String token = (String) session.getAttribute(CSRF);
            if (token == null) {
                byte[] bytes = new byte[32];
                RANDOM.nextBytes(bytes);
                token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                session.setAttribute(CSRF, token);
            }
            return token;
        }
    }

    /** Starts a clean session with a new id, so a session id planted before login is useless. */
    static void signIn(HttpServletRequest req, int userId, int version) {
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute(USER_ID, userId);
        session.setAttribute(VERSION, version);
    }
}
