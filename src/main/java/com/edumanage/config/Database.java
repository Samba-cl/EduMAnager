package com.edumanage.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import com.edumanage.util.AuditContext;

public final class Database {
    private Database() {}

    public static Connection getConnection() throws SQLException {
        Connection connection;
        if (Boolean.parseBoolean(AppConfig.get("edumanager.web-mode", "false"))) {
            String url = requiredEnvironment("EDU_DB_URL");
            String user = requiredEnvironment("EDU_DB_USER");
            String password = requiredEnvironment("EDU_DB_PASSWORD");
            connection = DriverManager.getConnection(url, user, password);
        } else {
            connection = DriverManager.getConnection(
                    AppConfig.get("db.url"),
                    AppConfig.get("db.user"),
                    AppConfig.get("db.password")
            );
        }

        try (PreparedStatement statement = connection.prepareStatement("SET @edumanager_actor_id = ?")) {
            Integer actorId = AuditContext.actorId();
            if (actorId == null) statement.setNull(1, java.sql.Types.INTEGER);
            else statement.setInt(1, actorId);
            statement.execute();
            return connection;
        } catch (SQLException ex) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                ex.addSuppressed(closeException);
            }
            throw ex;
        }
    }

    private static String requiredEnvironment(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Variable d'environnement obligatoire absente : " + name);
        }
        return value.trim();
    }
}
