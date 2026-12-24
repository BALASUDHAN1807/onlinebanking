package com.kdbank.web;

import com.kdbank.service.BankException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet({"/payees", "/payees/remove"})
public class PayeesServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        show(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        int userId = user(req).id();
        try {
            if (req.getServletPath().equals("/payees/remove")) {
                app().payees.remove(userId, id(req, "payee"), req.getRemoteAddr());
                success(req, "Payee removed.");
            } else {
                app().payees.add(userId, req.getParameter("number"), req.getParameter("nickname"), req.getRemoteAddr());
                success(req, "Payee added. Check that the account holder is who you expect before you send money.");
            }
            go(req, res, "/payees");
        } catch (BankException e) {
            req.setAttribute("error", e.getMessage());
            show(req, res);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("payees", app().payees.list(user(req).id()));
        view(req, res, "payees");
    }
}
