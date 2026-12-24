package com.kdbank.dao;

import com.kdbank.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class UserDao {
    public int insert(Connection con, String username, String fullName, String phone, String email,
                      String passwordHash, LocalDateTime now) throws SQLException {
        String sql = "INSERT INTO users(username, full_name, phone, email, password_hash, created_at)"
                + " VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, fullName);
            ps.setString(3, phone);
            ps.setString(4, email);
            ps.setString(5, passwordHash);
            ps.setObject(6, now);
            ps.executeUpdate();
            return Sql.generatedId(ps);
        }
    }

    public Optional<User> findById(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM users WHERE id=?")) {
            ps.setInt(1, id);
            return first(ps);
        }
    }

    /** Reads the row and holds it until the transaction ends, so parallel login attempts take turns. */
    public Optional<User> lock(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM users WHERE id=? FOR UPDATE")) {
            ps.setInt(1, id);
            return first(ps);
        }
    }

    /** Looks a person up by what they typed on the login page: username or mobile number. */
    public Optional<User> findByLogin(Connection con, String login) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM users WHERE username=? OR phone=?")) {
            ps.setString(1, login);
            ps.setString(2, login);
            return first(ps);
        }
    }

    public List<User> all(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM users ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) users.add(map(rs));
            return users;
        }
    }

    /** Counts one wrong attempt. The attempt that reaches the limit locks the login and restarts the count. */
    public void countFailure(Connection con, int id, int limit, LocalDateTime lockUntil) throws SQLException {
        // locked_until comes first because MySQL, unlike Postgres, lets later parts see earlier changes.
        String sql = "UPDATE users SET"
                + " locked_until = CASE WHEN failed_logins + 1 >= ? THEN ? ELSE locked_until END,"
                + " failed_logins = CASE WHEN failed_logins + 1 >= ? THEN 0 ELSE failed_logins + 1 END WHERE id=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setObject(2, lockUntil, Types.TIMESTAMP);
            ps.setInt(3, limit);
            ps.setInt(4, id);
            ps.executeUpdate();
        }
    }

    public void clearFailures(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE users SET failed_logins=0, locked_until=NULL WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public void updateEmail(Connection con, int id, String email) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET email=? WHERE id=?")) {
            ps.setString(1, email);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Also raises session_version, which signs out every other device. */
    public void updatePassword(Connection con, int id, String passwordHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE users SET password_hash=?, session_version=session_version+1 WHERE id=?")) {
            ps.setString(1, passwordHash);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private static Optional<User> first(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(map(rs)) : Optional.empty();
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("username"), rs.getString("full_name"),
                rs.getString("phone"), rs.getString("email"), rs.getString("password_hash"),
                rs.getString("role"), rs.getObject("locked_until", LocalDateTime.class),
                rs.getInt("session_version"), rs.getObject("created_at", LocalDateTime.class));
    }
}
