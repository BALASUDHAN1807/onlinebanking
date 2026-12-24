package com.kdbank.web;

import com.kdbank.service.BankException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet({"/profile", "/profile/email", "/profile/password"})
public class ProfileServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("activity", app().auth.recentActivity(user(req).id()));
        view(req, res, "profile");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            if (req.getServletPath().equals("/profile/password")) {
                String next = req.getParameter("next");
                if (next != null && !next.equals(req.getParameter("confirm"))) {
                    throw new BankException("The two new passwords don't match.");
                }
                int version = app().auth.changePassword(user(req), req.getParameter("current"), next, req.getRemoteAddr());
                Sessions.signIn(req, user(req).id(), version);
                success(req, "Password changed. Any other device has been logged out.");
            } else {
                app().auth.changeEmail(user(req), req.getParameter("email"), req.getRemoteAddr());
                success(req, "Email saved.");
            }
        } catch (BankException e) {
            error(req, e.getMessage());
        }
        go(req, res, "/profile");
    }
}
