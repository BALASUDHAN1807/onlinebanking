package com.kdbank.dao;

import com.kdbank.model.Account;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AccountDao {
    public int insert(Connection con, int userId, String number, String type, BigDecimal balance,
                      LocalDateTime now) throws SQLException {
        String sql = "INSERT INTO accounts(user_id, account_number, type, balance, created_at) VALUES(?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, number);
            ps.setString(3, type);
            ps.setBigDecimal(4, balance);
            ps.setObject(5, now);
            ps.executeUpdate();
            return Sql.generatedId(ps);
        }
    }

    public List<Account> findByUser(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM accounts WHERE user_id=? ORDER BY id")) {
            ps.setInt(1, userId);
            return list(ps);
        }
    }

    public List<Account> all(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM accounts ORDER BY user_id, id")) {
            return list(ps);
        }
    }

    public Optional<Account> findById(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM accounts WHERE id=?")) {
            ps.setInt(1, id);
            return list(ps).stream().findFirst();
        }
    }

    public Optional<Account> findByNumber(Connection con, String number) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM accounts WHERE account_number=?")) {
            ps.setString(1, number);
            return list(ps).stream().findFirst();
        }
    }

    /** Reads the row and holds it until the transaction ends, so nobody else can change the balance. */
    public Optional<Account> lock(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM accounts WHERE id=? FOR UPDATE")) {
            ps.setInt(1, id);
            return list(ps).stream().findFirst();
        }
    }

    public void setBalance(Connection con, int id, BigDecimal balance) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE accounts SET balance=? WHERE id=?")) {
            ps.setBigDecimal(1, balance);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void setStatus(Connection con, int id, String status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE accounts SET status=? WHERE id=?")) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private static List<Account> list(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Account> accounts = new ArrayList<>();
            while (rs.next()) {
                accounts.add(new Account(rs.getInt("id"), rs.getInt("user_id"), rs.getString("account_number"),
                        rs.getString("type"), rs.getBigDecimal("balance"), rs.getString("status")));
            }
            return accounts;
        }
    }
}
