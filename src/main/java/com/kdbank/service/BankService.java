package com.kdbank.service;

import com.kdbank.config.Database;
import com.kdbank.dao.AccountDao;
import com.kdbank.dao.PayeeDao;
import com.kdbank.dao.TransactionDao;
import com.kdbank.dao.UserDao;
import com.kdbank.model.Account;
import com.kdbank.model.Kind;
import com.kdbank.model.Transaction;
import com.kdbank.util.Money;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Every movement of money goes through here. Each one checks that the account belongs to the
 * person asking, locks the rows it changes, and writes the balance and the passbook line together.
 */
public final class BankService {
    public static final BigDecimal DAILY_LIMIT = new BigDecimal("100000.00");
    public static final BigDecimal MAX_DEPOSIT = new BigDecimal("200000.00");
    private static final String NOT_YOURS = "That account is not available.";
    private static final String REFERENCE_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Database db;
    private final Clock clock;
    private final AccountDao accounts = new AccountDao();
    private final TransactionDao transactions = new TransactionDao();
    private final PayeeDao payees = new PayeeDao();
    private final UserDao users = new UserDao();

    public BankService(Database db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public List<Account> accountsOf(int userId) {
        return db.transaction(con -> accounts.findByUser(con, userId));
    }

    public Account accountOf(int userId, int accountId) {
        return db.transaction(con -> owned(accounts.findById(con, accountId).orElse(null), userId));
    }

    public void deposit(int userId, int accountId, String amountText, String requestId) {
        BigDecimal amount = amount(amountText);
        if (amount.compareTo(MAX_DEPOSIT) > 0) {
            throw new BankException("You can deposit up to \u20B9" + Money.format(MAX_DEPOSIT) + " at a time.");
        }
        checkRequestId(requestId);
        db.transaction(con -> {
            Account account = owned(accounts.lock(con, accountId).orElse(null), userId);
            if (transactions.requestExists(con, accountId, requestId)) return null;
            checkOpen(account);
            LocalDateTime now = LocalDateTime.now(clock);
            post(con, account, Kind.DEPOSIT, amount, null, null, null, newReference(now), requestId, now);
            return null;
        });
    }

    public void withdraw(int userId, int accountId, String amountText, String requestId) {
        BigDecimal amount = amount(amountText);
        checkRequestId(requestId);
        db.transaction(con -> {
            Account account = owned(accounts.lock(con, accountId).orElse(null), userId);
            if (transactions.requestExists(con, accountId, requestId)) return null;
            LocalDateTime now = LocalDateTime.now(clock);
            checkCanPay(con, account, amount, now);
            post(con, account, Kind.WITHDRAWAL, amount, null, null, null, newReference(now), requestId, now);
            return null;
        });
    }

    /** Pays one of the customer's own accounts or a saved payee. */
    public void transfer(int userId, int fromId, String toNumber, String amountText, String noteText,
                         String requestId) {
        BigDecimal amount = amount(amountText);
        String note = note(noteText);
        checkRequestId(requestId);
        db.transaction(con -> {
            int toId = accounts.findByNumber(con, toNumber == null ? "" : toNumber)
                    .orElseThrow(() -> new BankException("Choose who to pay.")).id();
            if (fromId == toId) throw new BankException("Choose two different accounts.");

            // Always lock the lower id first. Two opposite transfers then queue instead of deadlocking.
            Account first = accounts.lock(con, Math.min(fromId, toId)).orElse(null);
            Account second = accounts.lock(con, Math.max(fromId, toId)).orElse(null);
            Account from = owned(fromId < toId ? first : second, userId);
            Account to = fromId < toId ? second : first;

            if (to.userId() != userId && !payees.exists(con, userId, toId)) {
                throw new BankException("Add this person as a payee before paying them.");
            }
            if (transactions.requestExists(con, fromId, requestId)) return null;
            if (to.frozen()) throw new BankException("The receiving account can't take payments right now.");

            LocalDateTime now = LocalDateTime.now(clock);
            checkCanPay(con, from, amount, now);
            String reference = newReference(now);
            boolean own = to.userId() == userId;
            String toName = own ? "own " + to.typeName().toLowerCase() : nameOf(con, to.userId());
            String fromName = own ? "own " + from.typeName().toLowerCase() : nameOf(con, userId);
            post(con, from, Kind.TRANSFER_OUT, amount, to.number(), toName, note, reference, requestId, now);
            post(con, to, Kind.TRANSFER_IN, amount, from.number(), fromName, note, reference, null, now);
            return null;
        });
    }

    /** One page of the passbook, newest first. */
    public List<Transaction> statement(int userId, int accountId, LocalDate from, LocalDate to, int limit, int offset) {
        return db.transaction(con -> {
            owned(accounts.findById(con, accountId).orElse(null), userId);
            return transactions.between(con, accountId, from, to, limit, offset);
        });
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    static String newReference(LocalDateTime now) {
        StringBuilder ref = new StringBuilder("KD").append(DateTimeFormatter.ofPattern("yyMMdd").format(now));
        for (int i = 0; i < 8; i++) ref.append(REFERENCE_CHARS.charAt(RANDOM.nextInt(REFERENCE_CHARS.length())));
        return ref.toString();
    }

    private void post(Connection con, Account account, Kind kind, BigDecimal amount, String otherNumber,
                      String otherName, String note, String reference, String requestId, LocalDateTime now)
            throws SQLException {
        BigDecimal balance = kind.credit() ? account.balance().add(amount) : account.balance().subtract(amount);
        accounts.setBalance(con, account.id(), balance);
        transactions.insert(con, new Transaction(0, account.id(), kind, amount, balance, otherNumber, otherName,
                note, reference, now), requestId);
    }

    private void checkCanPay(Connection con, Account account, BigDecimal amount, LocalDateTime now)
            throws SQLException {
        checkOpen(account);
        if (account.balance().compareTo(amount) < 0) {
            throw new BankException("Not enough money. This account has \u20B9" + Money.format(account.balance()) + ".");
        }
        BigDecimal spent = transactions.totalOutSince(con, account.id(), now.toLocalDate().atStartOfDay());
        if (spent.add(amount).compareTo(DAILY_LIMIT) > 0) {
            BigDecimal left = DAILY_LIMIT.subtract(spent).max(BigDecimal.ZERO);
            throw new BankException("That is over the daily limit of \u20B9" + Money.format(DAILY_LIMIT)
                    + ". You can still send or withdraw \u20B9" + Money.format(left) + " today.");
        }
    }

    private String nameOf(Connection con, int userId) throws SQLException {
        return users.findById(con, userId).orElseThrow().fullName();
    }

    /** A missing account and someone else's account give the same answer. */
    private static Account owned(Account account, int userId) {
        if (account == null || account.userId() != userId) throw new BankException(NOT_YOURS);
        return account;
    }

    private static void checkOpen(Account account) {
        if (account.frozen()) throw new BankException("This account is frozen. Contact the bank to use it again.");
    }

    private static BigDecimal amount(String text) {
        return Money.parse(text).orElseThrow(
                () -> new BankException("Enter an amount above zero, with up to two decimals."));
    }

    private static String note(String text) {
        String note = text == null ? "" : text.strip().replaceAll("[\\p{Cntrl}\\s]+", " ");
        if (note.length() > 80) throw new BankException("Keep the note under 80 characters.");
        return note.isEmpty() ? null : note;
    }

    private static void checkRequestId(String id) {
        if (id == null || !id.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")) {
            throw new BankException("This form is out of date. Open the page again and retry.");
        }
    }
}
