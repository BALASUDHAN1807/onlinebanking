package com.kdbank.service;

import com.kdbank.config.Database;
import com.kdbank.config.Database.DatabaseException;
import com.kdbank.dao.AccountDao;
import com.kdbank.dao.AuditDao;
import com.kdbank.dao.PayeeDao;
import com.kdbank.model.Account;
import com.kdbank.model.Payee;
import com.kdbank.util.AccountNumbers;
import com.kdbank.util.Text;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

public final class PayeeService {
    private final Database db;
    private final Clock clock;
    private final PayeeDao payees = new PayeeDao();
    private final AccountDao accounts = new AccountDao();
    private final AuditDao audit = new AuditDao();

    public PayeeService(Database db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public List<Payee> list(int userId) {
        return db.transaction(con -> payees.findByUser(con, userId));
    }

    public void add(int userId, String numberText, String nicknameText, String ip) {
        String number = numberText == null ? "" : numberText.replaceAll("\\s", "");
        String nickname = Text.oneLine(nicknameText);
        if (nickname.isEmpty() || nickname.length() > 40) throw new BankException("Enter a nickname of up to 40 characters.");
        if (!AccountNumbers.isValid(number)) {
            throw new BankException("That account number is not valid. Check the 12 digits for a typing mistake.");
        }
        try {
            db.transaction(con -> {
                Account account = accounts.findByNumber(con, number)
                        .orElseThrow(() -> new BankException("No KDBank account has that number."));
                if (account.userId() == userId) {
                    throw new BankException("That is your own account. You can already transfer to it.");
                }
                LocalDateTime now = LocalDateTime.now(clock);
                payees.insert(con, userId, account.id(), nickname, now);
                audit.add(con, userId, "PAYEE_ADDED", number, ip, now);
                return null;
            });
        } catch (DatabaseException e) {
            if (e.isDuplicate()) throw new BankException("You have already added this account.");
            throw e;
        }
    }

    public void remove(int userId, int payeeId, String ip) {
        db.transaction(con -> {
            if (!payees.delete(con, userId, payeeId)) throw new BankException("That payee is not on your list.");
            audit.add(con, userId, "PAYEE_REMOVED", null, ip, LocalDateTime.now(clock));
            return null;
        });
    }
}
