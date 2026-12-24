package com.kdbank.dao;

import com.kdbank.model.Kind;
import com.kdbank.model.Transaction;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TransactionDao {
    /** requestId is null for lines the customer did not submit, such as the receiving side of a transfer. */
    public void insert(Connection con, Transaction t, String requestId) throws SQLException {
        String sql = "INSERT INTO transactions(account_id, kind, amount, balance_after, counterparty_number,"
                + " counterparty_name, note, reference, request_id, created_at) VALUES(?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, t.accountId());
            ps.setString(2, t.kind().name());
            ps.setBigDecimal(3, t.amount());
            ps.setBigDecimal(4, t.balanceAfter());
            ps.setString(5, t.counterpartyNumber());
            ps.setString(6, t.counterpartyName());
            ps.setString(7, t.note());
            ps.setString(8, t.reference());
            ps.setString(9, requestId);
            ps.setObject(10, t.createdAt());
            ps.executeUpdate();
        }
    }

    public Optional<Transaction> findByRequest(Connection con, int accountId, String requestId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT * FROM transactions WHERE account_id=? AND request_id=?")) {
            ps.setInt(1, accountId);
            ps.setString(2, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public BigDecimal totalOutSince(Connection con, int accountId, LocalDateTime since) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM transactions"
                + " WHERE account_id=? AND created_at>=? AND kind IN ('WITHDRAWAL', 'TRANSFER_OUT')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setObject(2, since);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    /** Newest first. Both dates are included. */
    public List<Transaction> between(Connection con, int accountId, LocalDate from, LocalDate to,
                                     int limit, int offset) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE account_id=? AND created_at>=? AND created_at<?"
                + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setObject(2, from.atStartOfDay());
            ps.setObject(3, to.plusDays(1).atStartOfDay());
            ps.setInt(4, limit);
            ps.setInt(5, offset);
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaction> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    private static Transaction map(ResultSet rs) throws SQLException {
        return new Transaction(rs.getLong("id"), rs.getInt("account_id"), Kind.valueOf(rs.getString("kind")),
                rs.getBigDecimal("amount"), rs.getBigDecimal("balance_after"),
                rs.getString("counterparty_number"), rs.getString("counterparty_name"), rs.getString("note"),
                rs.getString("reference"), rs.getObject("created_at", LocalDateTime.class));
    }
}
