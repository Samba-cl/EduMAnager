
package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.PaymentTransaction;
import com.edumanage.service.UnitechPayService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Transactions de paiement en ligne.
 * Stockées dans la table "paiements" avec type_paiement = 'TRANSACTION' ;
 * parent_id pointe vers l'obligation (type_paiement = 'OBLIGATION').
 */
public class PaymentTransactionDAO {

    private static final String SELECT_TRANSACTION = """
            SELECT id, parent_id AS obligation_id, provider, reference,
                   montant_paye AS montant, mode_paiement AS moyen_paiement,
                   statut, date_creation, date_confirmation
            FROM paiements
            WHERE type_paiement = 'TRANSACTION'
            """;

    public void save(PaymentTransaction transaction) throws SQLException {

        String sql = """
            INSERT INTO paiements
            (student_id, type_paiement, parent_id, provider, reference, montant_paye, devise,
             mode_paiement, statut, date_creation, date_confirmation)
            SELECT o.student_id, 'TRANSACTION', o.id, ?, ?, ?, 'XOF', ?, ?, ?, ?
            FROM paiements o
            WHERE o.id = ?
              AND o.type_paiement = 'OBLIGATION'
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.provider());
            statement.setString(2, transaction.reference());
            statement.setBigDecimal(3, transaction.montant());
            statement.setString(4, transaction.moyenPaiement());
            statement.setString(5, transaction.statut());
            statement.setTimestamp(
                    6, Timestamp.valueOf(transaction.dateCreation())
            );

            if (transaction.dateConfirmation() != null) {
                statement.setTimestamp(
                        7, Timestamp.valueOf(transaction.dateConfirmation())
                );
            } else {
                statement.setNull(7, java.sql.Types.TIMESTAMP);
            }

            statement.setInt(8, transaction.obligationId());

            if (statement.executeUpdate() == 0) {
                throw new SQLException(
                        "Obligation de paiement introuvable : "
                                + transaction.obligationId()
                );
            }
        }
    }

    public List<PaymentTransaction> findByObligation(int obligationId)
            throws SQLException {

        List<PaymentTransaction> transactions = new ArrayList<>();

        String sql = SELECT_TRANSACTION + """
              AND parent_id = ?
            ORDER BY date_creation DESC
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, obligationId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    transactions.add(mapTransaction(result));
                }
            }
        }

        return transactions;
    }

    /**
     * Recherche une transaction par sa référence.
     */
    public PaymentTransaction findByReference(String reference)
            throws SQLException {

        String sql = SELECT_TRANSACTION + " AND reference = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, reference);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return mapTransaction(result);
                }
            }
        }

        return null;
    }

    /** Identifiant de l'apprenant propriétaire d'un checkout local. */
    public Integer findStudentIdByReference(String reference) throws SQLException {
        String sql = """
            SELECT student_id
            FROM paiements
            WHERE type_paiement = 'TRANSACTION'
              AND provider = ?
              AND reference = ?
            LIMIT 1
            """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, UnitechPayService.PROVIDER);
            statement.setString(2, reference);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("student_id") : null;
            }
        }
    }

    /**
     * Transactions en attente pour un candidat / apprenant et un fournisseur.
     */
    public List<PaymentTransaction> findEnAttenteParApprenant(int studentId, String provider)
            throws SQLException {

        List<PaymentTransaction> transactions = new ArrayList<>();

        String sql = SELECT_TRANSACTION + """
              AND student_id = ?
              AND statut = 'EN ATTENTE'
              AND provider = ?
            ORDER BY date_creation
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);
            statement.setString(2, provider);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    transactions.add(mapTransaction(result));
                }
            }
        }

        return transactions;
    }

    /**
     * Identifiants des candidats ayant un paiement en attente chez un fournisseur.
     */
    public List<Integer> apprenantsAvecPaiementEnAttente(String provider) throws SQLException {
        List<Integer> ids = new ArrayList<>();

        String sql = """
            SELECT DISTINCT student_id
            FROM paiements
            WHERE type_paiement = 'TRANSACTION'
              AND statut = 'EN ATTENTE'
              AND provider = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, provider);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    ids.add(result.getInt(1));
                }
            }
        }

        return ids;
    }

    /**
     * Met à jour le statut d'une transaction.
     * À appeler uniquement après vérification du statut auprès du fournisseur.
     */
    public boolean updateStatut(
            String reference,
            String provider,
            String statut,
            String moyenPaiement
    ) throws SQLException {

        if (!List.of("EN ATTENTE", "PAYÉ", "ÉCHOUÉ", "ANNULÉ")
                .contains(statut)) {
            throw new IllegalArgumentException("Statut invalide.");
        }

        String sql = """
            UPDATE paiements
            SET statut = ?,
                mode_paiement = COALESCE(?, mode_paiement),
                date_confirmation = CASE
                    WHEN ? = 'PAYÉ' THEN CURRENT_TIMESTAMP
                    ELSE date_confirmation
                END
            WHERE type_paiement = 'TRANSACTION'
              AND reference = ?
              AND statut = 'EN ATTENTE'
              AND provider = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, statut);
            statement.setString(2, moyenPaiement);
            statement.setString(3, statut);
            statement.setString(4, reference);
            statement.setString(5, provider);

            return statement.executeUpdate() > 0;
        }
    }

    private PaymentTransaction mapTransaction(ResultSet result)
            throws SQLException {

        Timestamp creation = result.getTimestamp("date_creation");
        Timestamp confirmation = result.getTimestamp("date_confirmation");

        return new PaymentTransaction(
                result.getInt("id"),
                result.getInt("obligation_id"),
                result.getString("provider"),
                result.getString("reference"),
                result.getBigDecimal("montant"),
                result.getString("moyen_paiement"),
                result.getString("statut"),
                creation.toLocalDateTime(),
                confirmation != null
                        ? confirmation.toLocalDateTime()
                        : null
        );
    }
}
