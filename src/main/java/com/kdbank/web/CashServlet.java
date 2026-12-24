package com.kdbank.web;

import com.kdbank.service.BankException;
import com.kdbank.util.Format;
import com.kdbank.util.Money;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Cash deposits and withdrawals, posted from the dashboard. */
@WebServlet({"/deposit", "/withdraw"})
public class CashServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        boolean deposit = req.getServletPath().equals("/deposit");
        int accountId = id(req, "account");
        String amount = req.getParameter("amount");
        String requestId = req.getParameter("requestId");
        try {
            boolean moved = deposit
                    ? app().bank.deposit(user(req).id(), accountId, amount, requestId)
                    : app().bank.withdraw(user(req).id(), accountId, amount, requestId);
            success(req, moved
                    ? Format.money(Money.parse(amount).orElseThrow()) + (deposit ? " deposited." : " withdrawn.")
                    : REPEATED);
        } catch (BankException e) {
            error(req, e.getMessage());
        }
        go(req, res, "/dashboard?account=" + accountId);
    }
}
