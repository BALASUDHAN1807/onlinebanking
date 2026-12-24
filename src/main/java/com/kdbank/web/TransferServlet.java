package com.kdbank.web;

import com.kdbank.service.BankException;
import com.kdbank.util.Format;
import com.kdbank.util.Money;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/transfer")
public class TransferServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        show(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        int from = id(req, "from");
        String amount = req.getParameter("amount");
        try {
            boolean moved = app().bank.transfer(user(req).id(), from, req.getParameter("to"), amount,
                    req.getParameter("note"), req.getParameter("requestId"));
            success(req, moved ? Format.money(Money.parse(amount).orElseThrow()) + " sent." : REPEATED);
            go(req, res, "/dashboard?account=" + from);
        } catch (BankException e) {
            req.setAttribute("error", e.getMessage());
            show(req, res);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("accounts", app().bank.accountsOf(user(req).id()));
        req.setAttribute("payees", app().payees.list(user(req).id()));
        req.setAttribute("fromId", id(req, "from"));
        view(req, res, "transfer");
    }
}
