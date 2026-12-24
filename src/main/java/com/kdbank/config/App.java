package com.kdbank.config;

import com.kdbank.service.AdminService;
import com.kdbank.service.AuthService;
import com.kdbank.service.BankService;
import com.kdbank.service.OtpSender;
import com.kdbank.service.PayeeService;
import java.time.Clock;
import java.time.ZoneId;

/** Everything the servlets need, built once when the server starts. */
public final class App implements AutoCloseable {
    /** Bank time. Dates on statements and the daily limit follow it wherever the server runs. */
    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    public final AuthService auth;
    public final BankService bank;
    public final PayeeService payees;
    public final AdminService admin;
    public final OtpSender otpSender;
    public final Clock clock;
    private final Database db;

    public App(AppConfig config) {
        clock = Clock.system(ZONE);
        db = Database.from(config);
        if (config.isOn("KDBANK_DB_SETUP")) db.createTables();
        auth = new AuthService(db, clock);
        bank = new BankService(db, clock);
        payees = new PayeeService(db, clock);
        admin = new AdminService(db, clock);
        otpSender = new OtpSender(config);
    }

    @Override
    public void close() {
        db.close();
    }
}
