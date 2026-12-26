package com.edumanage.web;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

import com.edumanage.config.Database;
import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Student;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.service.DashboardService;
import com.edumanage.service.FormateurDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService dashboardService = new DashboardService();
    private final FormateurDashboardService trainerDashboard = new FormateurDashboardService();
    private final CandidatureDAO candidatureDAO = new CandidatureDAO();
    private final TrainerDAO trainerDAO = new TrainerDAO();
    private final StudentDAO studentDAO = new StudentDAO();
    private final GradeDAO gradeDAO = new GradeDAO();

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> dashboard(@AuthenticationPrincipal User user) throws Exception {
        return switch (user.role()) {
            case "ADMINISTRATEUR", "GESTIONNAIRE_INSCRIPTIONS", "DIRECTEUR_PEDAGOGIQUE" -> adminDashboard();
            case "COMPTABLE" -> accountantDashboard();
            case "FORMATEUR" -> trainerDashboard(user);
            case "APPRENANT" -> studentDashboard(user);
            default -> Map.of();
        };
    }

    private Map<String, Object> adminDashboard() throws Exception {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("metrics", dashboardService.stats());
        result.put("candidaturesEnAttente", candidatureDAO.compter("EN_ATTENTE"));
        result.put("candidaturesValidees", candidatureDAO.compter("VALIDEE"));
        result.put("candidaturesRejetees", candidatureDAO.compter("REJETEE"));
        return result;
    }

    private Map<String, Object> accountantDashboard() throws Exception {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("metrics", dashboardService.stats());
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*) AS count_payments,
                            COALESCE(SUM(montant_paye), 0) AS collected
                     FROM paiements
                     WHERE type_paiement IN ('INSCRIPTION','SCOLARITE')
                     """);
             ResultSet rows = statement.executeQuery()) {
            if (rows.next()) {
                result.put("nombrePaiements", rows.getInt("count_payments"));
                result.put("totalEncaisse", rows.getBigDecimal("collected"));
            }
        }
        return result;
    }

    private Map<String, Object> trainerDashboard(User user) throws Exception {
        Trainer trainer = trainerDAO.findByEmail(user.email());
        if (trainer == null) return Map.of("metrics", Map.of(), "modules", 0);
        return Map.of("metrics", trainerDashboard.stats(trainer.id()));
    }

    private Map<String, Object> studentDashboard(User user) throws Exception {
        Student student = studentDAO.findByEmail(user.email());
        if (student == null) return Map.of("metrics", Map.of());
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Moyenne générale", gradeDAO.weightedAverage(student.id()));
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*) AS sessions,
                            SUM(CASE WHEN p.present = 1 THEN 1 ELSE 0 END) AS presences
                     FROM presences p
                     JOIN seances se ON se.id = p.session_id
                     WHERE p.student_id = ?
                     """)) {
            statement.setInt(1, student.id());
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    metrics.put("Séances suivies", rows.getInt("sessions"));
                    metrics.put("Présences", rows.getInt("presences"));
                }
            }
        }
        return Map.of("metrics", metrics);
    }
}
