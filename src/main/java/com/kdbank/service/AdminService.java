package com.kdbank.service;

import com.kdbank.config.Database;
import com.kdbank.dao.AccountDao;
import com.kdbank.dao.AuditDao;
import com.kdbank.dao.UserDao;
import com.kdbank.model.Account;
import com.kdbank.model.AuditEvent;
import com.kdbank.model.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Staff actions. Every change is written to the audit log with the name of whoever made it. */
public final class AdminService {
    public record Customer(User user, List<Account> accounts, boolean locked) { }

    private final Database db;
    private final Clock clock;
    private final UserDao users = new UserDao();
    private final AccountDao accounts = new AccountDao();
    private final AuditDao audit = new AuditDao();

    public AdminService(Database db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public List<Customer> customers() {
        LocalDateTime now = LocalDateTime.now(clock);
        return db.transaction(con -> {
            Map<Integer, List<Account>> byUser = accounts.all(con).stream()
                    .collect(Collectors.groupingBy(Account::userId));
            return users.all(con).stream()
                    .map(u -> new Customer(u, byUser.getOrDefault(u.id(), List.of()), u.lockedAt(now)))
                    .toList();
        });
    }

    public List<AuditEvent> auditLog() {
        return db.transaction(con -> audit.latest(con, 50));
    }

    public void setFrozen(User admin, int accountId, boolean frozen, String ip) {
        requireAdmin(admin);
        db.transaction(con -> {
            Account account = accounts.lock(con, accountId)
                    .orElseThrow(() -> new BankException("That account does not exist."));
            accounts.setStatus(con, accountId, frozen ? "FROZEN" : "ACTIVE");
            audit.add(con, admin.id(), frozen ? "ACCOUNT_FROZEN" : "ACCOUNT_UNFROZEN", account.number(), ip,
                    LocalDateTime.now(clock));
            return null;
        });
    }

    public void unlock(User admin, int userId, String ip) {
        requireAdmin(admin);
        db.transaction(con -> {
            User user = users.findById(con, userId)
                    .orElseThrow(() -> new BankException("That customer does not exist."));
            users.clearFailures(con, userId);
            audit.add(con, admin.id(), "LOGIN_UNLOCKED", user.username(), ip, LocalDateTime.now(clock));
            return null;
        });
    }

    private static void requireAdmin(User user) {
        if (!user.admin()) throw new BankException("Only staff can do that.");
    }
}
