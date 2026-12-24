package com.kdbank.web;

import com.kdbank.service.BankException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/register")
public class RegisterServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (user(req) != null) go(req, res, "/dashboard");
        else view(req, res, "register");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            String password = req.getParameter("password");
            if (password != null && !password.equals(req.getParameter("confirm"))) {
                throw new BankException("The two passwords don't match.");
            }
            app().auth.register(req.getParameter("username"), req.getParameter("fullName"),
                    req.getParameter("phone"), req.getParameter("email"), password, req.getRemoteAddr());
            success(req, "Your accounts are open. Log in to see them.");
            go(req, res, "/login");
        } catch (BankException e) {
            req.setAttribute("error", e.getMessage());
            view(req, res, "register");
        }
    }
}
