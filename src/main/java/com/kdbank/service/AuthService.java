package com.kdbank.service;

import com.kdbank.config.Database;
import com.kdbank.config.Database.DatabaseException;
import com.kdbank.dao.AccountDao;
import com.kdbank.dao.AuditDao;
import com.kdbank.dao.TransactionDao;
import com.kdbank.dao.UserDao;
import com.kdbank.model.AuditEvent;
import com.kdbank.model.Kind;
import com.kdbank.model.Transaction;
import com.kdbank.model.User;
import com.kdbank.util.AccountNumbers;
import com.kdbank.util.Passwords;
import com.kdbank.util.Text;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Registration, the two login steps, and password changes. */
public final class AuthService {
    static final int MAX_FAILURES = 5;
    static final int MAX_PASSWORD = 128;
    static final Duration LOCK_TIME = Duration.ofMinutes(15);
    static final String WRONG_LOGIN =
            "Those details don't match. After 5 wrong attempts, login is locked for 15 minutes.";

    private final Database db;
    private final Clock clock;
    private final UserDao users = new UserDao();
    private final AccountDao accounts = new AccountDao();
    private final TransactionDao transactions = new TransactionDao();
    private final AuditDao audit = new AuditDao();
    /** Checked when the username is unknown, so both cases take the same time. */
    private final String dummyHash = Passwords.hash("no such user");

    public AuthService(Database db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public int register(String username, String fullName, String phone, String email, String password, String ip) {
        String name = clean(fullName);
        String login = clean(username).toLowerCase(Locale.ROOT);
        String mobile = clean(phone);
        if (name.length() < 2 || name.length() > 80) throw new BankException("Enter your full name, up to 80 characters.");
        if (!login.matches("[a-z][a-z0-9_.]{3,29}")) {
            throw new BankException("Choose a username of 4 to 30 letters, numbers, dots or underscores, starting with a letter.");
        }
        if (!mobile.matches("[6-9][0-9]{9}")) throw new BankException("Enter a 10-digit Indian mobile number, without +91.");
        String mail = checkEmail(email);
        checkNewPassword(password, login, mobile);
        String hash = Passwords.hash(password);
        LocalDateTime now = LocalDateTime.now(clock);
        try {
            return db.transaction(con -> {
                int userId = users.insert(con, login, name, mobile, mail, hash, now);
                open(con, userId, "SAVINGS", new BigDecimal("1000.00"), now);
                open(con, userId, "CURRENT", new BigDecimal("500.00"), now);
                audit.add(con, userId, "REGISTERED", null, ip, now);
                return userId;
            });
        } catch (DatabaseException e) {
            if (e.isDuplicate()) throw new BankException("That username or mobile number is already registered.");
            throw e;
        }
    }

    /** Step one. Every failure gives the same message, so it never reveals which part was wrong. */
    public User checkPassword(String login, String password, String ip) {
        String typed = clean(login).toLowerCase(Locale.ROOT);
        Optional<User> found = db.transaction(con -> users.findByLogin(con, typed));
        boolean matches = matches(password, found.map(User::passwordHash).orElse(dummyHash));
        if (found.isEmpty() || attempt(found.get().id(), matches, "Wrong password", ip) != Attempt.ACCEPTED) {
            throw new BankException(WRONG_LOGIN);
        }
        return found.get();
    }

    /** Step two. Returns the user once the code is right. */
    public User checkOtp(OtpChallenge challenge, String typed, String ip) {
        OtpChallenge.Result result = challenge.check(typed, clock);
        if (result == OtpChallenge.Result.DEAD) throw new LoginExpiredException();
        if (result == OtpChallenge.Result.WRONG) {
            attempt(challenge.userId(), false, "Wrong code", ip);
            throw new BankException("That code is not right. Check it and try again.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        return db.transaction(con -> {
            User user = users.lock(con, challenge.userId()).orElseThrow(LoginExpiredException::new);
            if (user.lockedAt(now)) throw new LoginExpiredException();
            users.clearFailures(con, user.id());
            audit.add(con, user.id(), "LOGIN", null, ip, now);
            return user;
        });
    }

    public String phoneOf(int userId) {
        return db.transaction(con -> users.findById(con, userId)).orElseThrow(LoginExpiredException::new).phone();
    }

    /** Loads the user again on every request. Empty if their sessions have been signed out. */
    public Optional<User> findForSession(int userId, int sessionVersion) {
        return db.transaction(con -> users.findById(con, userId))
                .filter(user -> user.sessionVersion() == sessionVersion);
    }

    /** Returns the new session version, so the device that changed the password can stay signed in. */
    public int changePassword(User user, String current, String next, String ip) {
        Attempt attempt = attempt(user.id(), matches(current, user.passwordHash()), "Wrong current password", ip);
        if (attempt == Attempt.LOCKED) throw new BankException("Too many wrong attempts. Try again in 15 minutes.");
        if (attempt == Attempt.WRONG) throw new BankException("The current password is not right.");
        checkNewPassword(next, user.username(), user.phone());
        if (next.equals(current)) throw new BankException("Choose a password different from the current one.");
        String hash = Passwords.hash(next);
        return db.transaction(con -> {
            users.updatePassword(con, user.id(), hash);
            audit.add(con, user.id(), "PASSWORD_CHANGED", null, ip, LocalDateTime.now(clock));
            return users.findById(con, user.id()).orElseThrow().sessionVersion();
        });
    }

    public void changeEmail(User user, String email, String ip) {
        String mail = checkEmail(email);
        db.transaction(con -> {
            users.updateEmail(con, user.id(), mail);
            audit.add(con, user.id(), "EMAIL_CHANGED", null, ip, LocalDateTime.now(clock));
            return null;
        });
    }

    public List<AuditEvent> recentActivity(int userId) {
        return db.transaction(con -> audit.forUser(con, userId, 10));
    }

    private void open(Connection con, int userId, String type, BigDecimal balance, LocalDateTime now)
            throws SQLException {
        String number;
        do {
            number = AccountNumbers.generate(type);
        } while (accounts.findByNumber(con, number).isPresent());
        int id = accounts.insert(con, userId, number, type, balance, now);
        transactions.insert(con, new Transaction(0, id, Kind.OPENING, balance, balance, null, null, null,
                BankService.newReference(now), now), null);
    }

    private enum Attempt { ACCEPTED, WRONG, LOCKED }

    /**
     * Settles one password or code attempt while holding the user's row. Checking a password is slow,
     * so many guesses can be in flight at once. Looking at the lock only here, one attempt at a time,
     * means a burst of parallel guesses still gets no more than five tries.
     */
    private Attempt attempt(int userId, boolean correct, String detail, String ip) {
        LocalDateTime now = LocalDateTime.now(clock);
        return db.transaction(con -> {
            User user = users.lock(con, userId).orElseThrow(LoginExpiredException::new);
            if (user.lockedAt(now)) {
                audit.add(con, userId, "LOGIN_REFUSED", "Login is locked", ip, now);
                return Attempt.LOCKED;
            }
            if (correct) return Attempt.ACCEPTED;
            users.countFailure(con, userId, MAX_FAILURES, now.plus(LOCK_TIME));
            audit.add(con, userId, "LOGIN_FAILED", detail, ip, now);
            return Attempt.WRONG;
        });
    }

    private static boolean matches(String typed, String hash) {
        boolean plausible = typed != null && typed.length() <= MAX_PASSWORD;
        return Passwords.matches(plausible ? typed : "", hash) && plausible;
    }

    private static void checkNewPassword(String password, String username, String phone) {
        if (password == null || password.length() < 10 || password.length() > MAX_PASSWORD) {
            throw new BankException("Use a password of 10 to 128 characters.");
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (lower.contains(username) || lower.contains(phone)) {
            throw new BankException("The password can't contain your username or mobile number.");
        }
        if (password.chars().distinct().count() < 5) {
            throw new BankException("That password is too easy to guess. Use more varied characters.");
        }
    }

    private static String checkEmail(String email) {
        String mail = clean(email);
        if (mail.isEmpty()) return null;
        if (mail.length() > 100 || !mail.matches("[^\\s@<>\"]+@[^\\s@<>\".]+(\\.[^\\s@<>\".]+)+")) {
            throw new BankException("Enter a full email address, such as name@example.com, or leave it empty.");
        }
        return mail;
    }

    private static String clean(String text) {
        return Text.oneLine(text);
    }

    /** The code has expired or been used up, so the person has to start the login again. */
    public static final class LoginExpiredException extends BankException {
        private static final long serialVersionUID = 1L;

        public LoginExpiredException() {
            super("That code has expired or was tried too many times. Log in again to get a new one.");
        }
    }
}
