package com.kdbank.web;

import com.kdbank.model.Account;
import com.kdbank.model.Transaction;
import com.kdbank.service.BankException;
import com.kdbank.service.StatementFile;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** The full passbook for a period, on screen or as a PDF or CSV file. */
@WebServlet({"/statement", "/statement/download"})
public class StatementServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private static final int PAGE_SIZE = 20;
    private static final int MAX_LINES = 10_000;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        int userId = user(req).id();
        List<Account> accounts = app().bank.accountsOf(userId);
        if (accounts.isEmpty()) {
            go(req, res, "/profile");
            return;
        }
        int accountId = req.getParameter("account") == null ? accounts.get(0).id() : id(req, "account");
        Account account;
        try {
            account = app().bank.accountOf(userId, accountId);
        } catch (BankException e) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        LocalDate today = app().bank.today();
        LocalDate to = date(req, "to", today);
        LocalDate from = date(req, "from", to.minusDays(89));
        if (from.isAfter(to)) {
            LocalDate swap = from;
            from = to;
            to = swap;
        }

        if (req.getServletPath().equals("/statement/download")) {
            download(req, res, account, from, to);
            return;
        }
        int page = Math.min(Math.max(id(req, "page"), 1), 100_000);
        // One line more than a page tells us whether an older page exists.
        List<Transaction> lines = app().bank.statement(userId, account.id(), from, to, PAGE_SIZE + 1,
                (page - 1) * PAGE_SIZE);
        req.setAttribute("accounts", accounts);
        req.setAttribute("account", account);
        req.setAttribute("from", from);
        req.setAttribute("to", to);
        req.setAttribute("page", page);
        req.setAttribute("hasOlder", lines.size() > PAGE_SIZE);
        req.setAttribute("lines", lines.subList(0, Math.min(lines.size(), PAGE_SIZE)));
        view(req, res, "statement");
    }

    private void download(HttpServletRequest req, HttpServletResponse res, Account account, LocalDate from,
                          LocalDate to) throws IOException {
        List<Transaction> lines = app().bank.statement(user(req).id(), account.id(), from, to, MAX_LINES, 0);
        boolean csv = "csv".equals(req.getParameter("format"));
        byte[] file = csv ? StatementFile.csv(lines) : StatementFile.pdf(user(req), account, from, to, lines);
        res.setContentType(csv ? "text/csv; charset=UTF-8" : "application/pdf");
        res.setHeader("Content-Disposition", "attachment; filename=\"kdbank-" + account.number().substring(8) + "-"
                + from + "-to-" + to + (csv ? ".csv\"" : ".pdf\""));
        res.setContentLength(file.length);
        res.getOutputStream().write(file);
    }

    private static LocalDate date(HttpServletRequest req, String name, LocalDate fallback) {
        try {
            LocalDate date = LocalDate.parse(req.getParameter(name));
            return date.getYear() < 2000 || date.getYear() > 2100 ? fallback : date;
        } catch (DateTimeParseException | NullPointerException e) {
            return fallback;
        }
    }
}
