package com.kdbank.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** UTF-8 everywhere, plus browser security headers. */
public class HeadersFilter extends HttpFilter {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        res.setHeader("Content-Security-Policy",
                "default-src 'self'; object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'");
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");
        res.setHeader("Referrer-Policy", "same-origin");
        if (req.isSecure()) res.setHeader("Strict-Transport-Security", "max-age=31536000");
        if (req.getServletPath().startsWith("/static/")) {
            res.setHeader("Cache-Control", "max-age=3600");
        } else {
            // The back button must not show balances after logout.
            res.setHeader("Cache-Control", "no-store");
        }
        chain.doFilter(req, res);
    }
}
