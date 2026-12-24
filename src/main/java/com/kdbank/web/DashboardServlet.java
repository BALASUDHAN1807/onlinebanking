package com.kdbank.web;

import com.kdbank.model.Account;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/** The customer's accounts, with the latest passbook lines of the one that is open. */
@WebServlet("/dashboard")
public class DashboardServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        int userId = user(req).id();
        List<Account> accounts = app().bank.accountsOf(userId);
        if (accounts.isEmpty()) {
            go(req, res, "/profile");
            return;
        }
        int wanted = id(req, "account");
        Account open = accounts.stream().filter(a -> a.id() == wanted).findFirst().orElse(accounts.get(0));
        LocalDate today = app().bank.today();
        req.setAttribute("accounts", accounts);
        req.setAttribute("open", open);
        req.setAttribute("lines", app().bank.statement(userId, open.id(), LocalDate.of(2000, 1, 1), today, 8, 0));
        view(req, res, "dashboard");
    }
}
