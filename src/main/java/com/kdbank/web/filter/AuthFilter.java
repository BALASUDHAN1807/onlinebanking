package com.kdbank.web.filter;

import com.kdbank.config.App;
import com.kdbank.config.AppListener;
import com.kdbank.model.User;
import com.kdbank.web.Sessions;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/** Every page needs a login unless it is on the short public list, so a new page is protected by default. */
public class AuthFilter extends HttpFilter {
    private static final long serialVersionUID = 1L;
    private static final Set<String> PUBLIC = Set.of("", "/", "/login", "/otp", "/otp/resend", "/register");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getServletPath();
        if (path.startsWith("/static/")) {
            chain.doFilter(req, res);
            return;
        }
        Optional<User> user = currentUser(req);
        user.ifPresent(u -> req.setAttribute("user", u));
        if (user.isEmpty() && !PUBLIC.contains(path)) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if ((path.equals("/admin") || path.startsWith("/admin/")) && !user.get().admin()) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        chain.doFilter(req, res);
    }

    private Optional<User> currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute(Sessions.USER_ID) == null) return Optional.empty();
        App app = (App) getServletContext().getAttribute(AppListener.KEY);
        Optional<User> user = app.auth.findForSession((Integer) session.getAttribute(Sessions.USER_ID),
                (Integer) session.getAttribute(Sessions.VERSION));
        if (user.isEmpty()) session.invalidate();
        return user;
    }
}
