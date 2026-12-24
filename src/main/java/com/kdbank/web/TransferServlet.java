package com.kdbank.web;

import com.kdbank.service.BankException;
import com.kdbank.util.Format;
import com.kdbank.util.Money;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** The transfer form on the dashboard. */
@WebServlet("/transfer")
public class TransferServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String amount = req.getParameter("amount");
        String chosen = req.getParameter("to");
        String to = chosen == null || chosen.isBlank() ? req.getParameter("toNumber") : chosen;
        try {
            boolean moved = app().bank.transfer(user(req).id(), id(req, "from"), to, amount,
                    req.getParameter("note"), req.getParameter("requestId"));
            success(req, moved ? Format.money(Money.parse(amount).orElseThrow()) + " sent." : REPEATED);
        } catch (BankException e) {
            error(req, e.getMessage());
        }
        go(req, res, "/dashboard");
    }
}
