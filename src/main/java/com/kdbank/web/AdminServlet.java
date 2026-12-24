package com.kdbank.web;

import com.kdbank.service.BankException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Staff page. AuthFilter lets only admins reach it. */
@WebServlet({"/admin", "/admin/freeze", "/admin/unfreeze", "/admin/unlock"})
public class AdminServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("customers", app().admin.customers());
        req.setAttribute("events", app().admin.auditLog());
        view(req, res, "admin");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            switch (req.getServletPath()) {
                case "/admin/freeze" -> {
                    app().admin.setFrozen(user(req), id(req, "account"), true, req.getRemoteAddr());
                    success(req, "Account frozen.");
                }
                case "/admin/unfreeze" -> {
                    app().admin.setFrozen(user(req), id(req, "account"), false, req.getRemoteAddr());
                    success(req, "Account unfrozen.");
                }
                case "/admin/unlock" -> {
                    app().admin.unlock(user(req), id(req, "customer"), req.getRemoteAddr());
                    success(req, "Login unlocked.");
                }
                default -> throw new BankException("Unknown action.");
            }
        } catch (BankException e) {
            error(req, e.getMessage());
        }
        go(req, res, "/admin");
    }
}
