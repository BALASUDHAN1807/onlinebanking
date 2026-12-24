package com.kdbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kdbank.model.Account;
import com.kdbank.model.Transaction;
import com.kdbank.model.User;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "KDBANK_TEST_DB", matches = "true")
class BankServiceTest extends DatabaseTestBase {
    private int asha;
    private int ravi;

    @BeforeEach
    void twoCustomers() {
        asha = customer("Asha K");
        ravi = customer("Ravi M");
    }

    @Test
    void depositAndWithdrawUpdateBalanceAndPassbook() {
        int id = savings(asha).id();
        bank.deposit(asha, id, "250.50", request());
        bank.withdraw(asha, id, "100", request());
        amount("1150.50", savings(asha).balance());
        Transaction latest = bank.statement(asha, id, bank.today(), bank.today(), 10, 0).get(0);
        amount("1150.50", latest.balanceAfter());
        booksBalance(asha);
    }

    @Test
    void nobodyCanTouchSomeoneElsesAccount() {
        int hers = savings(asha).id();
        refused("not available", () -> bank.withdraw(ravi, hers, "10", request()));
        refused("not available", () -> bank.deposit(ravi, hers, "10", request()));
        refused("not available", () -> bank.transfer(ravi, hers, savings(ravi).number(), "10", "", request()));
        refused("not available", () -> bank.statement(ravi, hers, bank.today(), bank.today(), 10, 0));
        refused("not available", () -> bank.accountOf(ravi, hers));
        amount("1000.00", savings(asha).balance());
    }

    @Test
    void negativeAndOddAmountsAreRefused() {
        int id = savings(asha).id();
        for (String bad : new String[] {"-50", "0", "abc", "1.999", null}) {
            refused("above zero", () -> bank.deposit(asha, id, bad, request()));
            refused("above zero", () -> bank.withdraw(asha, id, bad, request()));
            refused("above zero", () -> bank.transfer(asha, id, current(asha).number(), bad, "", request()));
        }
        booksBalance(asha);
    }

    @Test
    void cannotSpendMoreThanTheBalance() {
        refused("Not enough money", () -> bank.withdraw(asha, savings(asha).id(), "1000.01", request()));
        amount("1000.00", savings(asha).balance());
    }

    @Test
    void transferNeedsASavedPayee() {
        Account from = savings(asha);
        Account to = savings(ravi);
        refused("Add this person as a payee", () -> bank.transfer(asha, from.id(), to.number(), "300", "", request()));
        payees.add(asha, to.number(), "Ravi", "test");
        bank.transfer(asha, from.id(), to.number(), "300", " rent\n june ", request());
        amount("700.00", savings(asha).balance());
        amount("1300.00", savings(ravi).balance());

        Transaction out = bank.statement(asha, from.id(), bank.today(), bank.today(), 1, 0).get(0);
        Transaction in = bank.statement(ravi, to.id(), bank.today(), bank.today(), 1, 0).get(0);
        assertEquals("Transfer to Ravi M", out.particulars());
        assertEquals("Transfer from Asha K", in.particulars());
        assertEquals("rent june", in.note());
        assertEquals(out.reference(), in.reference());
        booksBalance(asha);
        booksBalance(ravi);
    }

    @Test
    void transferToTheSameAccountIsRefused() {
        refused("two different", () -> bank.transfer(asha, savings(asha).id(), savings(asha).number(), "1", "", request()));
        refused("Choose who to pay", () -> bank.transfer(asha, savings(asha).id(), "", "1", "", request()));
    }

    @Test
    void sendingTheSameFormTwicePaysOnce() {
        String form = request();
        for (int i = 0; i < 3; i++) bank.transfer(asha, savings(asha).id(), current(asha).number(), "100", "", form);
        amount("900.00", savings(asha).balance());
        amount("600.00", current(asha).balance());
    }

    @Test
    void aUsedFormCannotClaimADifferentPayment() {
        String form = request();
        assertTrue(bank.deposit(asha, savings(asha).id(), "500", form));
        assertFalse(bank.deposit(asha, savings(asha).id(), "500.00", form));
        refused("already used", () -> bank.withdraw(asha, savings(asha).id(), "500", form));
        refused("already used", () -> bank.deposit(asha, savings(asha).id(), "501", form));
        amount("1500.00", savings(asha).balance());
    }

    @Test
    void theSameFormSentAtTheSameMomentPaysOnce() throws Exception {
        int id = savings(asha).id();
        String to = current(asha).number();
        String form = request();
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 20; i++) tasks.add(() -> bank.transfer(asha, id, to, "100", "", form));
        assertEquals(1, countTrue(tasks));
        amount("900.00", savings(asha).balance());
    }

    @Test
    void dailyLimitCoversWithdrawalsAndTransfersAndResets() {
        int id = savings(asha).id();
        bank.deposit(asha, id, "200000", request());
        bank.withdraw(asha, id, "60000", request());
        bank.transfer(asha, id, current(asha).number(), "30000", "", request());
        refused("\u20B910,000.00 today", () -> bank.withdraw(asha, id, "10000.01", request()));
        bank.withdraw(asha, id, "10000", request());
        clock.advance(Duration.ofDays(1));
        bank.withdraw(asha, id, "100000", request());
        booksBalance(asha);
    }

    @Test
    void frozenAccountsCannotMoveMoney() {
        User staff = new User(asha, "staff", "Staff", "", null, "", "ADMIN", null, 1, LocalDateTime.now(clock));
        payees.add(ravi, savings(asha).number(), "Asha", "test");
        admin.setFrozen(staff, savings(asha).id(), true, "test");
        refused("frozen", () -> bank.withdraw(asha, savings(asha).id(), "1", request()));
        refused("frozen", () -> bank.deposit(asha, savings(asha).id(), "1", request()));
        refused("can't take payments", () -> bank.transfer(ravi, savings(ravi).id(), savings(asha).number(), "1", "", request()));
        admin.setFrozen(staff, savings(asha).id(), false, "test");
        bank.withdraw(asha, savings(asha).id(), "1", request());
    }

    @Test
    void simultaneousWithdrawalsNeverOverdraw() throws Exception {
        int id = savings(asha).id();
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 25; i++) tasks.add(() -> succeeds(() -> bank.withdraw(asha, id, "1000", request())));
        assertEquals(1, countTrue(tasks));
        amount("0.00", savings(asha).balance());
        booksBalance(asha);
    }

    @Test
    void simultaneousWithdrawalsRespectTheDailyLimit() throws Exception {
        int id = savings(asha).id();
        bank.deposit(asha, id, "200000", request());
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) tasks.add(() -> succeeds(() -> bank.withdraw(asha, id, "40000", request())));
        assertEquals(2, countTrue(tasks));
    }

    @Test
    void oppositeTransfersDoNotDeadlock() throws Exception {
        payees.add(asha, savings(ravi).number(), "Ravi", "test");
        payees.add(ravi, savings(asha).number(), "Asha", "test");
        Account a = savings(asha);
        Account r = savings(ravi);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            tasks.add(() -> succeeds(() -> bank.transfer(asha, a.id(), r.number(), "10", "", request())));
            tasks.add(() -> succeeds(() -> bank.transfer(ravi, r.id(), a.number(), "10", "", request())));
        }
        assertEquals(40, countTrue(tasks));
        amount("1000.00", savings(asha).balance());
        booksBalance(asha);
        booksBalance(ravi);
    }

    private static boolean succeeds(Runnable action) {
        try {
            action.run();
            return true;
        } catch (BankException e) {
            return false;
        }
    }

    private static long countTrue(List<Callable<Boolean>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(20);
        try {
            long count = 0;
            for (Future<Boolean> f : pool.invokeAll(tasks)) if (f.get()) count++;
            return count;
        } finally {
            pool.shutdown();
        }
    }
}
