package com.kdbank.dao;

import com.kdbank.model.Payee;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class PayeeDao {
    public void insert(Connection con, int userId, int accountId, String nickname, LocalDateTime now)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO payees(user_id, account_id, nickname, created_at) VALUES(?,?,?,?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, accountId);
            ps.setString(3, nickname);
            ps.setObject(4, now);
            ps.executeUpdate();
        }
    }

    public List<Payee> findByUser(Connection con, int userId) throws SQLException {
        String sql = "SELECT p.id, p.nickname, u.full_name, a.account_number FROM payees p"
                + " JOIN accounts a ON a.id=p.account_id JOIN users u ON u.id=a.user_id"
                + " WHERE p.user_id=? ORDER BY p.nickname, p.id";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Payee> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Payee(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
                }
                return list;
            }
        }
    }

    public boolean exists(Connection con, int userId, int accountId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM payees WHERE user_id=? AND account_id=?")) {
            ps.setInt(1, userId);
            ps.setInt(2, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** The user id is part of the condition, so nobody can remove another person's payee. */
    public boolean delete(Connection con, int userId, int payeeId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM payees WHERE id=? AND user_id=?")) {
            ps.setInt(1, payeeId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }
}
