package com.edumanage.service;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.PaiementCandidatureDAO;
import com.edumanage.dao.PaymentObligationDAO;
import com.edumanage.dao.PaymentTransactionDAO;
import com.edumanage.model.PaymentTransaction;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Coordination des checkouts UnitechPay, des candidatures et de leur suivi en base. */
public class UnitechPayCandidatureService {

    public record ResultatVerification(int payes, int annules, int enAttente, List<String> problemes) {}

    private final PaymentObligationDAO obligationDAO = new PaymentObligationDAO();
    private final PaymentTransactionDAO transactionDAO = new PaymentTransactionDAO();
    private final PaiementCandidatureDAO paiementDAO = new PaiementCandidatureDAO();

    public UnitechPayService.DemandePaiement creerLien(
            CandidatureDAO.Candidature candidature,
            double montant
    ) throws SQLException, IOException, InterruptedException {
        if (!UnitechPayService.estConfigure()) {
            throw new IllegalStateException(
                    "UnitechPay n'est pas configuré. Renseignez UNITECHPAY_API_KEY dans unitechpay.properties.");
        }
        if (!"VALIDEE".equals(candidature.statut)) {
            throw new IllegalArgumentException("Seules les candidatures validées peuvent être payées.");
        }

        long montantEntier = Math.round(montant);
        if (montantEntier < UnitechPayService.MONTANT_MINIMUM
                || montantEntier > UnitechPayService.MONTANT_MAXIMUM) {
            throw new IllegalArgumentException(
                    "UnitechPay accepte les montants de " + UnitechPayService.MONTANT_MINIMUM + " à "
                            + UnitechPayService.MONTANT_MAXIMUM + " FCFA.");
        }

        double reste = paiementDAO.resteAPayer(candidature.id);
        if (montantEntier > reste + 0.001) {
            throw new IllegalArgumentException("Le montant dépasse le solde restant (" + reste + " FCFA).");
        }
        if (!transactionDAO.findEnAttenteParApprenant(
                candidature.id, UnitechPayService.PROVIDER).isEmpty()) {
            throw new IllegalStateException(
                    "Un checkout UnitechPay est déjà en attente pour ce candidat. "
                            + "Vérifiez-le ou annulez-le avant d'en créer un autre.");
        }

        String reference = "EDU-C" + candidature.id + "-" + System.currentTimeMillis();
        int obligationId = obligationDAO.save(
                reference, candidature.id, BigDecimal.valueOf(montantEntier), UnitechPayService.PROVIDER);

        UnitechPayService.DemandePaiement demande;
        try {
            demande = UnitechPayService.demanderPaiement(
                    reference,
                    montantEntier,
                    "Inscription - " + candidature.formation,
                    candidature.prenom + " " + candidature.nom,
                    candidature.email,
                    candidature.telephone);
        } catch (IOException | RuntimeException e) {
            obligationDAO.updateStatut(obligationId, UnitechPayService.PROVIDER, "ÉCHOUÉ");
            throw e;
        } catch (InterruptedException e) {
            obligationDAO.updateStatut(obligationId, UnitechPayService.PROVIDER, "ÉCHOUÉ");
            Thread.currentThread().interrupt();
            throw e;
        }

        transactionDAO.save(new PaymentTransaction(
                0, obligationId, UnitechPayService.PROVIDER, demande.checkoutId(),
                BigDecimal.valueOf(montantEntier), null, "EN ATTENTE", LocalDateTime.now(), null));
        return demande;
    }

    public String lienPaiement(CandidatureDAO.Candidature candidature)
            throws SQLException, IOException, InterruptedException {
        List<PaymentTransaction> pending = transactionDAO.findEnAttenteParApprenant(
                candidature.id, UnitechPayService.PROVIDER);
        if (!pending.isEmpty()) {
            return UnitechPayService.lienDepuisCheckoutId(pending.get(0).reference());
        }

        candidature.montant = new CandidatureDAO().actualiserMontantSiAucunVersement(candidature.id);
        double reste = paiementDAO.resteAPayer(candidature.id);
        if (reste <= 0.001) {
            throw new IllegalArgumentException("Cette candidature est déjà intégralement payée.");
        }
        return creerLien(candidature, reste).lienPaiement();
    }

    public ResultatVerification verifierTous(Integer utilisateurId)
            throws SQLException, InterruptedException {
        int payes = 0;
        int annules = 0;
        int enAttente = 0;
        List<String> problemes = new ArrayList<>();

        if (!UnitechPayService.estConfigure()) {
            return new ResultatVerification(0, 0, 0, problemes);
        }

        for (int id : transactionDAO.apprenantsAvecPaiementEnAttente(UnitechPayService.PROVIDER)) {
            ResultatVerification result = verifier(id, utilisateurId);
            payes += result.payes();
            annules += result.annules();
            enAttente += result.enAttente();
            problemes.addAll(result.problemes());
        }
        return new ResultatVerification(payes, annules, enAttente, problemes);
    }

    public ResultatVerification verifier(int candidatureId, Integer utilisateurId)
            throws SQLException, InterruptedException {
        int payes = 0;
        int annules = 0;
        int enAttente = 0;
        List<String> problemes = new ArrayList<>();

        for (PaymentTransaction transaction : transactionDAO.findEnAttenteParApprenant(
                candidatureId, UnitechPayService.PROVIDER)) {
            UnitechPayService.StatutPaiement status;
            try {
                status = UnitechPayService.verifierStatut(transaction.reference());
            } catch (IOException | RuntimeException e) {
                problemes.add("Checkout " + transaction.reference() + " : " + e.getMessage());
                enAttente++;
                continue;
            }

            switch (status.etat()) {
                case PAYE -> {
                    if (transactionDAO.updateStatut(
                            transaction.reference(), UnitechPayService.PROVIDER, "PAYÉ", status.moyenPaiement())) {
                        obligationDAO.updateStatut(
                                transaction.obligationId(), UnitechPayService.PROVIDER, "PAYÉ");
                        try {
                            paiementDAO.enregistrer(candidatureId, transaction.montant().doubleValue(),
                                    UnitechPayService.PROVIDER, transaction.reference(), utilisateurId);
                            payes++;
                        } catch (SQLException | RuntimeException e) {
                            problemes.add("ATTENTION : UnitechPay a confirmé " + transaction.montant()
                                    + " FCFA (checkout " + transaction.reference()
                                    + "), mais le versement n'a pas pu être enregistré : "
                                    + e.getMessage() + ". Enregistrez-le manuellement.");
                        }
                    }
                }
                case ANNULE -> {
                    if (transactionDAO.updateStatut(
                            transaction.reference(), UnitechPayService.PROVIDER, "ANNULÉ", status.moyenPaiement())) {
                        obligationDAO.updateStatut(
                                transaction.obligationId(), UnitechPayService.PROVIDER, "ANNULÉ");
                        annules++;
                    }
                }
                default -> enAttente++;
            }
        }
        return new ResultatVerification(payes, annules, enAttente, problemes);
    }

    /** Annule localement les checkouts en attente après avoir revérifié leur état auprès d'UnitechPay. */
    public ResultatVerification annulerEnAttente(int candidatureId, Integer utilisateurId)
            throws SQLException, InterruptedException {
        ResultatVerification before = verifier(candidatureId, utilisateurId);
        if (!before.problemes().isEmpty()) return before;

        int annules = before.annules();
        for (PaymentTransaction transaction : transactionDAO.findEnAttenteParApprenant(
                candidatureId, UnitechPayService.PROVIDER)) {
            if (transactionDAO.updateStatut(
                    transaction.reference(), UnitechPayService.PROVIDER, "ANNULÉ", null)) {
                obligationDAO.updateStatut(
                        transaction.obligationId(), UnitechPayService.PROVIDER, "ANNULÉ");
                annules++;
            }
        }
        return new ResultatVerification(before.payes(), annules, 0, before.problemes());
    }
}
