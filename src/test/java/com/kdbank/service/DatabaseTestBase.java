package com.kdbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.kdbank.config.AppConfig;
import com.kdbank.config.Database;
import com.kdbank.model.Account;
import java.math.BigDecimal;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.function.Executable;

/**
 * Base for tests that need a real MySQL database. They run only when KDBANK_TEST_DB is "true",
 * with the usual KDBANK_DB_ settings pointing at a database made just for tests.
 * Each test makes its own customers, so nothing has to be wiped.
 */
@EnabledIfEnvironmentVariable(named = "KDBANK_TEST_DB", matches = "true")
abstract class DatabaseTestBase {
    static final String PASSWORD = "a long enough one";

    protected final TestClock clock = new TestClock();
    protected Database db;
    protected AuthService auth;
    protected BankService bank;
    protected PayeeService payees;
    protected AdminService admin;

    @BeforeEach
    void connect() {
        db = Database.from(new AppConfig(System.getenv(), new Properties()));
        auth = new AuthService(db, clock);
        bank = new BankService(db, clock);
        payees = new PayeeService(db, clock);
        admin = new AdminService(db, clock);
    }

    @AfterEach
    void disconnect() {
        db.close();
    }

    protected static String newPhone() {
        return "9" + String.format("%09d", ThreadLocalRandom.current().nextInt(1_000_000_000));
    }

    protected static String newName() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    protected int customer(String fullName) {
        return auth.register(newName(), fullName, newPhone(), "", PASSWORD, "test");
    }

    protected Account savings(int userId) {
        return bank.accountsOf(userId).get(0);
    }

    protected Account current(int userId) {
        return bank.accountsOf(userId).get(1);
    }

    protected static String request() {
        return UUID.randomUUID().toString();
    }

    protected static void refused(String messagePart, Executable action) {
        String message = assertThrows(BankException.class, action).getMessage();
        assertEquals(true, message.contains(messagePart), message);
    }

    protected static void amount(String expected, BigDecimal actual) {
        assertEquals(new BigDecimal(expected), actual);
    }

    /** The balance must always equal the sum of the passbook lines. */
    protected void booksBalance(int userId) {
        List<Account> accounts = bank.accountsOf(userId);
        for (Account a : accounts) {
            BigDecimal sum = bank.statement(userId, a.id(), bank.today().minusYears(1), bank.today().plusDays(5), 1000, 0)
                    .stream().map(t -> t.credit() ? t.amount() : t.amount().negate())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(a.balance(), sum);
        }
    }
}
