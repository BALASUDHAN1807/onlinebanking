package com.kdbank.service;

import com.kdbank.config.Database;
import com.kdbank.dao.AccountDao;
import com.kdbank.dao.TransactionDao;
import com.kdbank.dao.UserDao;
import com.kdbank.model.Account;
import com.kdbank.model.Kind;
import com.kdbank.model.Transaction;
import com.kdbank.util.AccountNumbers;
import com.kdbank.util.Money;
import com.kdbank.util.Text;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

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

    /** Returns false if this exact form was already processed, in which case nothing moves again. */
    public boolean deposit(int userId, int accountId, String amountText, String requestId) {
        BigDecimal amount = amount(amountText);
        if (amount.compareTo(MAX_DEPOSIT) > 0) {
            throw new BankException("You can deposit up to \u20B9" + Money.format(MAX_DEPOSIT) + " at a time.");
        }
        checkRequestId(requestId);
        return db.transaction(con -> {
            Account account = owned(accounts.lock(con, accountId).orElse(null), userId);
            if (alreadyDone(con, accountId, requestId, Kind.DEPOSIT, amount, null)) return false;
            checkOpen(account);
            LocalDateTime now = LocalDateTime.now(clock);
            post(con, account, Kind.DEPOSIT, amount, null, null, null, newReference(now), requestId, now);
            return true;
        });
    }

    /** Returns false if this exact form was already processed. */
    public boolean withdraw(int userId, int accountId, String amountText, String requestId) {
        BigDecimal amount = amount(amountText);
        checkRequestId(requestId);
        return db.transaction(con -> {
            Account account = owned(accounts.lock(con, accountId).orElse(null), userId);
            if (alreadyDone(con, accountId, requestId, Kind.WITHDRAWAL, amount, null)) return false;
            LocalDateTime now = LocalDateTime.now(clock);
            checkCanPay(con, account, amount, now);
            post(con, account, Kind.WITHDRAWAL, amount, null, null, null, newReference(now), requestId, now);
            return true;
        });
    }

    /** Pays any KDBank account. Returns false if this form was already processed. */
    public boolean transfer(int userId, int fromId, String toNumber, String amountText, String noteText,
                         String requestId) {
        BigDecimal amount = amount(amountText);
        String note = note(noteText);
        String number = toNumber == null ? "" : toNumber.replaceAll("\\s", "");
        if (number.isEmpty()) throw new BankException("Choose who to pay, or enter their account number.");
        if (!AccountNumbers.isValid(number)) {
            throw new BankException("That account number is not valid. Check the 12 digits for a typing mistake.");
        }
        checkRequestId(requestId);
        return db.transaction(con -> {
            int toId = accounts.findByNumber(con, number)
                    .orElseThrow(() -> new BankException("No KDBank account has that number.")).id();
            if (fromId == toId) throw new BankException("Choose two different accounts.");

            // Always lock the lower id first. Two opposite transfers then queue instead of deadlocking.
            Account first = accounts.lock(con, Math.min(fromId, toId)).orElse(null);
            Account second = accounts.lock(con, Math.max(fromId, toId)).orElse(null);
            Account from = owned(fromId < toId ? first : second, userId);
            Account to = fromId < toId ? second : first;

            if (alreadyDone(con, fromId, requestId, Kind.TRANSFER_OUT, amount, to.number())) return false;
            if (to.frozen()) throw new BankException("The receiving account can't take payments right now.");

            LocalDateTime now = LocalDateTime.now(clock);
            checkCanPay(con, from, amount, now);
            String reference = newReference(now);
            boolean own = to.userId() == userId;
            String toName = own ? "own " + to.typeName().toLowerCase() : nameOf(con, to.userId());
            String fromName = own ? "own " + from.typeName().toLowerCase() : nameOf(con, userId);
            post(con, from, Kind.TRANSFER_OUT, amount, to.number(), toName, note, reference, requestId, now);
            post(con, to, Kind.TRANSFER_IN, amount, from.number(), fromName, note, reference, null, now);
            return true;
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

    /**
     * Each form carries a one-time id. The same id with the same details is a double click. The same id
     * with different details is an old page being reused, and saying "done" for that would be a lie.
     */
    private boolean alreadyDone(Connection con, int accountId, String requestId, Kind kind, BigDecimal amount,
                                String toNumber) throws SQLException {
        Transaction earlier = transactions.findByRequest(con, accountId, requestId).orElse(null);
        if (earlier == null) return false;
        if (earlier.kind() == kind && earlier.amount().compareTo(amount) == 0
                && Objects.equals(earlier.counterpartyNumber(), toNumber)) {
            return true;
        }
        throw new BankException("That form was already used, so nothing was moved. Fill it in again.");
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
        String note = Text.oneLine(text);
        if (note.length() > 80) throw new BankException("Keep the note under 80 characters.");
        return note.isEmpty() ? null : note;
    }

    private static void checkRequestId(String id) {
        if (id == null || !id.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")) {
            throw new BankException("This form is out of date. Open the page again and retry.");
        }
    }
}
