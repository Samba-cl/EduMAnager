package com.edumanage.web;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.edumanage.config.Database;
import com.edumanage.dao.CertificateDAO;
import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.JustificatifDAO;
import com.edumanage.dao.PaiementCandidatureDAO;
import com.edumanage.dao.PaymentDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.dao.SubjectDAO;
import com.edumanage.dao.SupportCoursDAO;
import com.edumanage.model.Certificate;
import com.edumanage.model.Grade;
import com.edumanage.model.PaiementCandidature;
import com.edumanage.model.Payment;
import com.edumanage.model.Session;
import com.edumanage.model.Student;
import com.edumanage.model.Subject;
import com.edumanage.model.User;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('APPRENANT')")
public class StudentPortalController {
    private final StudentDAO studentDAO = new StudentDAO();
    private final SubjectDAO subjectDAO = new SubjectDAO();
    private final GradeDAO gradeDAO = new GradeDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final PaiementCandidatureDAO applicationPayments = new PaiementCandidatureDAO();
    private final JustificatifDAO absences = new JustificatifDAO();
    private final SupportCoursDAO supports = new SupportCoursDAO();
    private final CertificateDAO certificates = new CertificateDAO();

    @GetMapping("/profile")
    public Student profile(@AuthenticationPrincipal User user) throws Exception { return student(user); }

    @GetMapping("/cours")
    public List<Subject> courses(@AuthenticationPrincipal User user) throws Exception {
        return subjectDAO.forStudent(student(user).id());
    }

    @GetMapping("/notes")
    public List<Grade> grades(@AuthenticationPrincipal User user) throws Exception {
        return gradeDAO.findByStudent(student(user).id());
    }

    @GetMapping("/paiements")
    public Map<String, Object> payments(@AuthenticationPrincipal User user) throws Exception {
        Student student = student(user);
        return Map.of("scolarite", paymentDAO.findByStudent(student.id()),
                "inscription", applicationPayments.findByCandidature(student.id()),
                "totalInscription", applicationPayments.totalPaye(student.id()),
                "soldeInscription", applicationPayments.resteAPayer(student.id()));
    }

    @GetMapping("/absences")
    public List<JustificatifDAO.Absence> absences(@AuthenticationPrincipal User user) throws Exception {
        return absences.forStudent(student(user).id());
    }

    @GetMapping("/supports")
    public List<SupportCoursDAO.SupportCours> supports(@AuthenticationPrincipal User user) throws Exception {
        Student student = student(user);
        return supports.forCohort(student.cohortId());
    }

    @GetMapping("/emploi-du-temps")
    public List<Session> schedule(@AuthenticationPrincipal User user) throws Exception {
        Student student = student(user);
        String sql = """
                SELECT id, cohort_id, date_session, heure_debut, heure_fin, sujet, description
                FROM seances
                WHERE cohort_id=? AND date_session >= CURDATE()
                ORDER BY date_session, heure_debut
                """;
        List<Session> result = new ArrayList<>();
        try (Connection connection = Database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, student.cohortId());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new Session(rows.getInt("id"), rows.getInt("cohort_id"),
                        rows.getDate("date_session").toLocalDate(),
                        rows.getTime("heure_debut") == null ? null : rows.getTime("heure_debut").toLocalTime(),
                        rows.getTime("heure_fin") == null ? null : rows.getTime("heure_fin").toLocalTime(),
                        rows.getString("sujet"), rows.getString("description")));
            }
        }
        return result;
    }

    @GetMapping("/certificat")
    public Certificate certificate(@AuthenticationPrincipal User user) throws Exception {
        return certificates.findByStudent(student(user).id());
    }

    @GetMapping("/resume")
    public Map<String, Object> summary(@AuthenticationPrincipal User user) throws Exception {
        Student student = student(user);
        return Map.of("moyenne", gradeDAO.weightedAverage(student.id()),
                "minutesAbsenceNonJustifiees", absences.minutesAbsenceNonJustifiees(student.id()),
                "cours", subjectDAO.forStudent(student.id()).size());
    }

    private Student student(User user) throws Exception {
        Student student = studentDAO.findByEmail(user.email());
        if (student == null) throw new IllegalArgumentException("Aucun dossier apprenant actif n’est associé à ce compte.");
        return student;
    }
}
