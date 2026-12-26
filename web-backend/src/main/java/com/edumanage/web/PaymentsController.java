package com.edumanage.web;

import java.util.List;
import java.util.Map;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.PaiementCandidatureDAO;
import com.edumanage.dao.PaymentDAO;
import com.edumanage.dao.PaymentObligationDAO;
import com.edumanage.dao.PaymentTransactionDAO;
import com.edumanage.model.Payment;
import com.edumanage.model.PaymentObligation;
import com.edumanage.model.PaymentTransaction;
import com.edumanage.model.User;
import com.edumanage.service.UnitechPayCandidatureService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@PreAuthorize("hasAnyRole('ADMINISTRATEUR','COMPTABLE')")
public class PaymentsController {
    private final PaymentDAO schoolPayments = new PaymentDAO();
    private final PaymentObligationDAO obligations = new PaymentObligationDAO();
    private final PaymentTransactionDAO transactions = new PaymentTransactionDAO();
    private final PaiementCandidatureDAO applicationPayments = new PaiementCandidatureDAO();
    private final CandidatureDAO applications = new CandidatureDAO();

    @GetMapping("/scolarite")
    public List<Payment> schoolPayments(@RequestParam(defaultValue = "") String q) throws Exception {
        return q.isBlank() ? schoolPayments.findAll() : schoolPayments.search(q);
    }

    @GetMapping("/obligations")
    public List<PaymentObligation> obligations() throws Exception { return obligations.findAll(); }

    @GetMapping("/obligations/{id}/transactions")
    public List<PaymentTransaction> transactions(@PathVariable int id) throws Exception {
        return transactions.findByObligation(id);
    }

    @GetMapping("/candidatures")
    public List<CandidatureDAO.Candidature> candidates(@RequestParam(defaultValue = "") String q) throws Exception {
        return applications.rechercher(q);
    }

    @GetMapping("/candidatures/{id}/versements")
    public Map<String, Object> candidatePayments(@PathVariable int id) throws Exception {
        return Map.of("versements", applicationPayments.findByCandidature(id),
                "totalPaye", applicationPayments.totalPaye(id),
                "resteAPayer", applicationPayments.resteAPayer(id));
    }

    @PostMapping("/candidatures/{id}/versements")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Integer> recordPayment(@PathVariable int id,
                                              @Valid @RequestBody ManualPayment input,
                                              @AuthenticationPrincipal User user) throws Exception {
        int paymentId = applicationPayments.enregistrer(
                id, input.montant(), input.modePaiement(), input.reference(), user.id());
        return Map.of("id", paymentId);
    }

    @PostMapping("/candidatures/{id}/transmettre")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transmitCandidate(@PathVariable int id, @AuthenticationPrincipal User user) throws Exception {
        if (!applications.transmettre(id, user.id())) {
            throw new IllegalArgumentException("La candidature n’est pas encore entièrement payée.");
        }
    }

    @PostMapping("/verifier-unitechpay")
    public UnitechPayCandidatureService.ResultatVerification verifyPayments(
            @AuthenticationPrincipal User user) throws Exception {
        return new UnitechPayCandidatureService().verifierTous(user.id());
    }

    public record ManualPayment(@Positive double montant,
                                @NotBlank String modePaiement,
                                String reference) {}
}
