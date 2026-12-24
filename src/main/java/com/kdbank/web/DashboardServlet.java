package com.kdbank.web;

import com.kdbank.model.Account;
import com.kdbank.model.Transaction;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The customer's accounts with their latest transactions, and the transfer form. */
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
        LocalDate today = app().bank.today();
        Map<Integer, List<Transaction>> transactions = new HashMap<>();
        for (Account a : accounts) {
            transactions.put(a.id(), app().bank.statement(userId, a.id(), LocalDate.of(2000, 1, 1), today, 5, 0));
        }
        req.setAttribute("accounts", accounts);
        req.setAttribute("transactions", transactions);
        req.setAttribute("payees", app().payees.list(userId));
        view(req, res, "dashboard");
    }
}
