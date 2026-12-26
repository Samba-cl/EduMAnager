package com.edumanage.web;

import java.util.List;
import java.util.Map;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.CertificateDAO;
import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.FormationDAO;
import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.SessionDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.dao.SubjectDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.Formation;
import com.edumanage.model.Grade;
import com.edumanage.model.Session;
import com.edumanage.model.Student;
import com.edumanage.model.Subject;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.service.EmailService;
import com.edumanage.service.UnitechPayCandidatureService;
import com.edumanage.service.UnitechPayService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/manage")
@PreAuthorize("hasAnyRole('ADMINISTRATEUR','GESTIONNAIRE_INSCRIPTIONS','DIRECTEUR_PEDAGOGIQUE')")
public class ManagementController {
    private final FormationDAO formations = new FormationDAO();
    private final CohortDAO cohorts = new CohortDAO();
    private final TrainerDAO trainers = new TrainerDAO();
    private final StudentDAO students = new StudentDAO();
    private final SubjectDAO subjects = new SubjectDAO();
    private final SessionDAO sessions = new SessionDAO();
    private final GradeDAO grades = new GradeDAO();
    private final CandidatureDAO candidatures = new CandidatureDAO();
    private final CertificateDAO certificates = new CertificateDAO();

    @GetMapping("/formations")
    public List<Formation> formations(@RequestParam(defaultValue = "") String q) throws Exception {
        return formations.search(q);
    }

    @PostMapping("/formations")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void saveFormation(@Valid @RequestBody Formation input) throws Exception { formations.save(input); }

    @DeleteMapping("/formations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void deleteFormation(@PathVariable int id) throws Exception { formations.delete(id); }

    @GetMapping("/cohortes")
    public List<Cohort> cohorts(@RequestParam(defaultValue = "") String q) throws Exception { return cohorts.search(q); }

    @PostMapping("/cohortes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void saveCohort(@Valid @RequestBody Cohort input) throws Exception { cohorts.save(input); }

    @DeleteMapping("/cohortes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void deleteCohort(@PathVariable int id) throws Exception { cohorts.delete(id); }

    @GetMapping("/formateurs")
    public List<Trainer> trainers(@RequestParam(defaultValue = "") String q) throws Exception { return trainers.search(q); }

    @PostMapping("/formateurs")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void saveTrainer(@Valid @RequestBody Trainer input) throws Exception { trainers.save(input); }

    @DeleteMapping("/formateurs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void deleteTrainer(@PathVariable int id) throws Exception { trainers.delete(id); }

    @GetMapping("/apprenants")
    public List<Student> students(@RequestParam(defaultValue = "") String q) throws Exception { return students.search(q); }

    @PostMapping("/apprenants")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void saveStudent(@Valid @RequestBody Student input) throws Exception { students.save(input); }

    @DeleteMapping("/apprenants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public void deleteStudent(@PathVariable int id) throws Exception { students.delete(id); }

    @GetMapping("/matieres")
    public List<Subject> subjects(@RequestParam(defaultValue = "") String q) throws Exception { return subjects.search(q); }

    @PostMapping("/matieres")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void saveSubject(@Valid @RequestBody Subject input) throws Exception { subjects.save(input); }

    @DeleteMapping("/matieres/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void deleteSubject(@PathVariable int id) throws Exception { subjects.delete(id); }

    @GetMapping("/sessions")
    public List<Session> sessions(@RequestParam(defaultValue = "") String q) throws Exception { return sessions.search(q); }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void saveSession(@Valid @RequestBody Session input) throws Exception { sessions.save(input); }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void deleteSession(@PathVariable int id) throws Exception { sessions.delete(id); }

    @GetMapping("/notes")
    public List<Grade> grades(@RequestParam(defaultValue = "") String q) throws Exception { return grades.search(q); }

    @GetMapping("/certificats")
    public List<com.edumanage.model.Certificate> certificates(@RequestParam(defaultValue = "") String q) throws Exception {
        return certificates.find(q);
    }

    @PostMapping("/certificats/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void issueCertificate(@PathVariable int studentId) throws Exception { certificates.generate(studentId); }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void saveGrade(@Valid @RequestBody Grade input) throws Exception { grades.save(input); }

    @DeleteMapping("/notes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMINISTRATEUR','DIRECTEUR_PEDAGOGIQUE')")
    public void deleteGrade(@PathVariable int id) throws Exception { grades.delete(id); }

    @GetMapping("/candidatures")
    public List<CandidatureDAO.Candidature> applications(@RequestParam(defaultValue = "") String q) throws Exception {
        return candidatures.rechercher(q);
    }

    @PostMapping("/candidatures/{id}/decision")
    public Map<String, Object> decideApplication(
            @PathVariable int id,
            @Valid @RequestBody DecisionRequest decision,
            @AuthenticationPrincipal User user) throws Exception {
        CandidatureDAO.Candidature application = candidatures.rechercher("").stream()
                .filter(candidate -> candidate.id == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Candidature introuvable."));

        if (decision.acceptee()) {
            if (decision.montant() == null || decision.montant() <= 0) {
                throw new IllegalArgumentException("Le montant à payer doit être supérieur à zéro.");
            }
            if (!candidatures.valider(id, user.id(), decision.montant())) {
                throw new IllegalArgumentException("Cette candidature n’est plus en attente.");
            }
            String paymentLink = null;
            String mailStatus = "NON_CONFIGURÉ";
            String message = "Décision enregistrée. Configurez le paiement et le courrier pour envoyer le message.";
            try {
                if (UnitechPayService.estConfigure()) {
                    CandidatureDAO.Candidature validated = candidatures.rechercher("").stream()
                            .filter(candidate -> candidate.id == id)
                            .findFirst().orElse(application);
                    paymentLink = new UnitechPayCandidatureService().lienPaiement(validated);
                    EmailService.envoyerDecisionCandidature(validated.email, validated.prenom, validated.nom,
                            validated.formation, true, null, paymentLink, decision.montant());
                    mailStatus = "ENVOYÉ";
                    message = "Candidature acceptée et e-mail envoyé.";
                }
            } catch (Exception mailOrPaymentError) {
                mailStatus = "ÉCHEC";
                message = "Décision enregistrée, mais le lien de paiement ou l’e-mail n’a pas pu être envoyé.";
            }
            return Map.of("decisionEnregistree", true, "email", mailStatus, "message", message,
                    "lienPaiement", paymentLink == null ? "" : paymentLink);
        }

        String motif = decision.motif() == null ? "" : decision.motif().trim();
        if (!candidatures.rejeter(id, user.id(), motif)) {
            throw new IllegalArgumentException("Cette candidature ne peut plus être rejetée.");
        }
        String mailStatus = "ÉCHEC";
        String message = "Décision enregistrée, mais l’e-mail n’a pas pu être envoyé.";
        try {
            EmailService.envoyerDecisionCandidature(application.email, application.prenom, application.nom,
                    application.formation, false, motif);
            mailStatus = "ENVOYÉ";
            message = "Candidature rejetée et e-mail envoyé.";
        } catch (Exception ignored) {
            // La décision reste enregistrée ; l'interface affiche l'état du courrier.
        }
        return Map.of("decisionEnregistree", true, "email", mailStatus, "message", message);
    }

    public record DecisionRequest(boolean acceptee, @Positive Double montant, String motif) {}
}
