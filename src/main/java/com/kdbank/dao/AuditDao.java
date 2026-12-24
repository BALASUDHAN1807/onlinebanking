package com.kdbank.dao;

import com.kdbank.model.AuditEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class AuditDao {
    private static final String SELECT = "SELECT u.username, l.event, l.detail, l.ip, l.created_at"
            + " FROM audit_log l LEFT JOIN users u ON u.id=l.user_id";

    public void add(Connection con, Integer userId, String event, String detail, String ip, LocalDateTime now)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO audit_log(user_id, event, detail, ip, created_at) VALUES(?,?,?,?,?)")) {
            if (userId == null) ps.setNull(1, Types.INTEGER);
            else ps.setInt(1, userId);
            ps.setString(2, event);
            ps.setString(3, detail);
            ps.setString(4, ip);
            ps.setObject(5, now);
            ps.executeUpdate();
        }
    }

    public List<AuditEvent> forUser(Connection con, int userId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE l.user_id=? ORDER BY l.id DESC LIMIT ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            return list(ps);
        }
    }

    public List<AuditEvent> latest(Connection con, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " ORDER BY l.id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            return list(ps);
        }
    }

    private static List<AuditEvent> list(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<AuditEvent> events = new ArrayList<>();
            while (rs.next()) {
                events.add(new AuditEvent(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getObject(5, LocalDateTime.class)));
            }
            return events;
        }
    }
}
