package com.kdbank.web;

import com.kdbank.config.App;
import com.kdbank.config.AppListener;
import com.kdbank.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Small helpers shared by every page. */
abstract class BaseServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected App app() {
        return (App) getServletContext().getAttribute(AppListener.KEY);
    }

    /** The signed-in user. AuthFilter has already loaded it for every page that needs one. */
    protected static User user(HttpServletRequest req) {
        return (User) req.getAttribute("user");
    }

    protected static void view(HttpServletRequest req, HttpServletResponse res, String name)
            throws ServletException, IOException {
        req.setAttribute("csrf", Sessions.csrfToken(req.getSession()));
        req.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(req, res);
    }

    /** Sends the browser to another page, so refreshing never repeats a payment. */
    protected static void go(HttpServletRequest req, HttpServletResponse res, String path) throws IOException {
        res.sendRedirect(req.getContextPath() + path);
    }

    /** What to say when the same form arrives twice. */
    protected static final String REPEATED = "That was already done, so it was not repeated.";

    /** Messages that survive one redirect. */
    protected static void success(HttpServletRequest req, String message) {
        req.getSession().setAttribute("flashSuccess", message);
    }

    protected static void error(HttpServletRequest req, String message) {
        req.getSession().setAttribute("flashError", message);
    }

    /** An id from the request, or 0 (which matches no row) if it is missing or not a number. */
    protected static int id(HttpServletRequest req, String name) {
        try {
            return Integer.parseInt(req.getParameter(name));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
