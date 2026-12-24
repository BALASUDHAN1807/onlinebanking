package com.kdbank.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

final class Sql {
    private Sql() { }

    static int generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (!rs.next()) throw new SQLException("The database returned no generated id");
            return rs.getInt(1);
        }
    }
}
