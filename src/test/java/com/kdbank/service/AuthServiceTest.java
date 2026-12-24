package com.kdbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kdbank.model.User;
import java.time.Duration;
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
class AuthServiceTest extends DatabaseTestBase {
    private final String username = newName();
    private final String phone = newPhone();

    @BeforeEach
    void register() {
        auth.register(username, "Asha K", phone, "asha@example.com", PASSWORD, "test");
    }

    @Test
    void loginWorksWithUsernameOrPhoneThenCode() {
        assertEquals(username, auth.checkPassword(phone, PASSWORD, "test").username());
        User user = auth.checkPassword(username.toUpperCase(), PASSWORD, "test");
        OtpChallenge otp = new OtpChallenge(user.id(), clock);
        assertEquals(user.id(), auth.checkOtp(otp, otp.code(), "test").id());
    }

    @Test
    void unknownUserAndWrongPasswordLookTheSame() {
        refused(AuthService.WRONG_LOGIN, () -> auth.checkPassword("nobody_here", PASSWORD, "test"));
        refused(AuthService.WRONG_LOGIN, () -> auth.checkPassword(username, "wrong password", "test"));
    }

    @Test
    void fiveWrongPasswordsLockLoginForFifteenMinutes() {
        for (int i = 0; i < 5; i++) refused("don't match", () -> auth.checkPassword(username, "wrong password", "test"));
        refused("don't match", () -> auth.checkPassword(username, PASSWORD, "test"));
        clock.advance(Duration.ofMinutes(16));
        auth.checkPassword(username, PASSWORD, "test");
    }

    @Test
    void aBurstOfParallelGuessesGetsNoExtraTries() throws Exception {
        User user = auth.checkPassword(username, PASSWORD, "test");
        ExecutorService pool = Executors.newFixedThreadPool(20);
        try {
            List<Callable<Boolean>> guesses = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                guesses.add(() -> {
                    try {
                        auth.checkPassword(username, "wrong password", "test");
                        return true;
                    } catch (BankException e) {
                        return false;
                    }
                });
            }
            for (Future<Boolean> guess : pool.invokeAll(guesses)) assertFalse(guess.get());
        } finally {
            pool.shutdown();
        }
        long counted = auth.recentActivity(user.id()).stream().filter(e -> e.event().equals("LOGIN_FAILED")).count();
        assertTrue(counted <= 5, "guesses counted: " + counted);
        refused("don't match", () -> auth.checkPassword(username, PASSWORD, "test"));
    }

    @Test
    void wrongCodesLockLoginEvenAcrossFreshLogins() {
        int userId = auth.checkPassword(username, PASSWORD, "test").id();
        for (int i = 0; i < 5; i++) {
            OtpChallenge otp = new OtpChallenge(userId, clock);
            refused("not right", () -> auth.checkOtp(otp, "wrong", "test"));
        }
        refused("don't match", () -> auth.checkPassword(username, PASSWORD, "test"));
        OtpChallenge otp = new OtpChallenge(userId, clock);
        refused("expired", () -> auth.checkOtp(otp, otp.code(), "test"));
    }

    @Test
    void changingThePasswordSignsOutOtherSessions() {
        User user = auth.checkPassword(username, PASSWORD, "test");
        refused("not right", () -> auth.changePassword(user, "wrong password", "another long one", "test"));
        int version = auth.changePassword(user, PASSWORD, "another long one", "test");
        assertFalse(auth.findForSession(user.id(), user.sessionVersion()).isPresent());
        assertTrue(auth.findForSession(user.id(), version).isPresent());
        auth.checkPassword(username, "another long one", "test");
    }

    @Test
    void registrationChecksItsInput() {
        refused("already registered", () -> auth.register(username, "Copy", newPhone(), "", PASSWORD, "test"));
        refused("already registered", () -> auth.register(newName(), "Copy", phone, "", PASSWORD, "test"));
        refused("full name", () -> auth.register(newName(), "", newPhone(), "", PASSWORD, "test"));
        refused("username", () -> auth.register("a b", "Asha", newPhone(), "", PASSWORD, "test"));
        refused("mobile", () -> auth.register(newName(), "Asha", "hello", "", PASSWORD, "test"));
        refused("email", () -> auth.register(newName(), "Asha", newPhone(), "not-an-email", PASSWORD, "test"));
        refused("email", () -> auth.register(newName(), "Asha", newPhone(), "a@b..com", PASSWORD, "test"));
        auth.register(newName(), "Asha", newPhone(), "asha.k+bank@mail.example.co.in", PASSWORD, "test");
        refused("10 to 128", () -> auth.register(newName(), "Asha", newPhone(), "", "short", "test"));
        refused("easy to guess", () -> auth.register(newName(), "Asha", newPhone(), "", "aaaaaaaaaaaa", "test"));
    }

    @Test
    void payeesBelongToTheirOwner() {
        int other = customer("Ravi M");
        int me = auth.checkPassword(username, PASSWORD, "test").id();
        payees.add(me, savings(other).number(), "Ravi", "test");
        refused("already added", () -> payees.add(me, savings(other).number(), "Ravi again", "test"));
        refused("your own", () -> payees.add(me, savings(me).number(), "Me", "test"));
        refused("not valid", () -> payees.add(me, "123456789012", "Typo", "test"));
        int id = payees.list(me).get(0).id();
        refused("not on your list", () -> payees.remove(other, id, "test"));
        payees.remove(me, id, "test");
        assertTrue(payees.list(me).isEmpty());
    }

    @Test
    void customersCannotUseStaffActions() {
        User user = auth.checkPassword(username, PASSWORD, "test");
        refused("Only staff", () -> admin.setFrozen(user, 1, true, "test"));
        refused("Only staff", () -> admin.unlock(user, 1, "test"));
    }
}
