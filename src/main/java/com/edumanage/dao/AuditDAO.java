package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.AuditEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Lecture du journal d'audit, sans accès aux valeurs personnelles modifiées. */
public class AuditDAO {
    public List<AuditEntry> recent(String search) throws SQLException {
        String value = "%" + (search == null ? "" : search.trim()) + "%";
        String sql = """
            SELECT a.id, a.actor_user_id,
                   COALESCE(u.username, CONCAT('Compte #', a.actor_user_id), 'Système') AS actor,
                   a.entity_table, a.operation, a.entity_id, a.occurred_at
            FROM journal_audit a
            LEFT JOIN utilisateurs u ON u.id = a.actor_user_id
            WHERE a.entity_table LIKE ? OR a.operation LIKE ? OR a.entity_id LIKE ?
               OR CAST(a.actor_user_id AS CHAR) LIKE ? OR COALESCE(u.username, '') LIKE ?
            ORDER BY a.id DESC
            LIMIT 1000
            """;
        List<AuditEntry> entries = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) statement.setString(i, value);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    int rawActorId = rows.getInt("actor_user_id");
                    Integer actorId = rows.wasNull() ? null : rawActorId;
                    Timestamp timestamp = rows.getTimestamp("occurred_at");
                    entries.add(new AuditEntry(rows.getLong("id"), actorId,
                            rows.getString("actor"), rows.getString("entity_table"),
                            rows.getString("operation"), rows.getString("entity_id"),
                            timestamp == null ? null : timestamp.toLocalDateTime()));
                }
            }
        }
        return entries;
    }
}
