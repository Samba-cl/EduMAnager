package com.edumanage.web;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.edumanage.config.Database;
import com.edumanage.dao.AttendanceDAO;
import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.JustificatifDAO;
import com.edumanage.dao.SessionDAO;
import com.edumanage.dao.SubjectDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Attendance;
import com.edumanage.model.Cohort;
import com.edumanage.model.Grade;
import com.edumanage.model.Session;
import com.edumanage.model.Subject;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
@RequestMapping("/api/trainer")
@PreAuthorize("hasRole('FORMATEUR')")
public class TrainerPortalController {
    private final TrainerDAO trainerDAO = new TrainerDAO();
    private final CohortDAO cohortDAO = new CohortDAO();
    private final SessionDAO sessionDAO = new SessionDAO();
    private final SubjectDAO subjectDAO = new SubjectDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final GradeDAO gradeDAO = new GradeDAO();
    private final JustificatifDAO justificatifDAO = new JustificatifDAO();

    @GetMapping("/cohortes")
    public List<Cohort> cohorts(@AuthenticationPrincipal User user,
                                @RequestParam(defaultValue = "") String q) throws Exception {
        Trainer trainer = trainer(user);
        return cohortDAO.findByTrainer(trainer.id(), q);
    }

    @GetMapping("/sessions")
    public List<Session> sessions(@AuthenticationPrincipal User user,
                                  @RequestParam(defaultValue = "") String q) throws Exception {
        Trainer trainer = trainer(user);
        return sessionDAO.findByTrainer(trainer.id(), q);
    }

    @GetMapping("/matieres")
    public List<Subject> subjects(@AuthenticationPrincipal User user) throws Exception {
        Trainer trainer = trainer(user);
        List<Subject> result = new ArrayList<>();
        for (Cohort cohort : cohortDAO.findByTrainer(trainer.id(), "")) {
            subjectDAO.forCohort(cohort.id()).stream()
                    .filter(subject -> subject.trainerId() == trainer.id())
                    .forEach(result::add);
        }
        return result;
    }

    @GetMapping("/sessions/{id}/presences")
    public AttendanceView attendance(@AuthenticationPrincipal User user, @PathVariable int id) throws Exception {
        Trainer trainer = trainer(user);
        Session session = ownedSession(id, trainer.id());
        List<StudentAttendance> students = new ArrayList<>();
        Map<Integer, Boolean> present = attendanceDAO.findBySession(id);
        String sql = "SELECT id, matricule, nom, prenom FROM apprenants WHERE cohort_id=? ORDER BY nom, prenom";
        try (Connection connection = Database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, session.cohortId());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    int studentId = rows.getInt("id");
                    students.add(new StudentAttendance(studentId, rows.getString("matricule"),
                            rows.getString("nom"), rows.getString("prenom"), present.getOrDefault(studentId, false)));
                }
            }
        }
        return new AttendanceView(id, students);
    }

    @PostMapping("/sessions/{id}/presences")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveAttendance(@AuthenticationPrincipal User user,
                               @PathVariable int id,
                               @Valid @RequestBody AttendanceUpdate input) throws Exception {
        Trainer trainer = trainer(user);
        Session session = ownedSession(id, trainer.id());
        List<Attendance> rows = input.students().stream()
                .map(student -> new Attendance(student.studentId(), id, student.present()))
                .toList();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM apprenants WHERE id=? AND cohort_id=?")) {
            for (StudentPresence student : input.students()) {
                statement.setInt(1, student.studentId());
                statement.setInt(2, session.cohortId());
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    if (result.getInt(1) != 1) throw new IllegalArgumentException("Un apprenant ne fait pas partie de cette cohorte.");
                }
            }
        }
        attendanceDAO.saveAll(id, rows);
    }

    @GetMapping("/notes")
    public List<Grade> grades(@AuthenticationPrincipal User user) throws Exception {
        Trainer trainer = trainer(user);
        String sql = """
                SELECT DISTINCT n.id, n.student_id, n.matiere, n.note, n.coefficient
                FROM notes n
                JOIN apprenants a ON a.id = n.student_id
                JOIN matieres m ON m.cohort_id = a.cohort_id AND m.nom = n.matiere
                WHERE m.trainer_id = ?
                ORDER BY n.matiere, n.student_id
                """;
        List<Grade> result = new ArrayList<>();
        try (Connection connection = Database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, trainer.id());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new Grade(rows.getInt("id"), rows.getInt("student_id"),
                        rows.getString("matiere"), rows.getDouble("note"), rows.getDouble("coefficient")));
            }
        }
        return result;
    }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveGrade(@AuthenticationPrincipal User user, @Valid @RequestBody GradeInput input) throws Exception {
        Trainer trainer = trainer(user);
        String sql = """
                SELECT COUNT(*) FROM matieres m
                JOIN cohortes c ON c.id=m.cohort_id
                JOIN apprenants a ON a.cohort_id=c.id
                WHERE m.trainer_id=? AND a.id=? AND m.nom=?
                """;
        try (Connection connection = Database.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, trainer.id());
            statement.setInt(2, input.studentId());
            statement.setString(3, input.matiere());
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                if (result.getInt(1) == 0) throw new IllegalArgumentException("Cette matière ou cet apprenant ne vous est pas affecté.");
            }
        }
        gradeDAO.save(new Grade(input.id(), input.studentId(), input.matiere(), input.note(), input.coefficient()));
    }

    @GetMapping("/justificatifs")
    public List<JustificatifDAO.Absence> justifications(@AuthenticationPrincipal User user) throws Exception {
        return justificatifDAO.justifieesForTrainer(trainer(user).id());
    }

    @PostMapping("/justificatifs/{presenceId}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decideJustification(@AuthenticationPrincipal User user,
                                    @PathVariable int presenceId,
                                    @RequestBody JustificationDecision input) throws Exception {
        justificatifDAO.decider(presenceId, trainer(user).id(), user.id(), input.acceptee());
    }

    private Trainer trainer(User user) throws Exception {
        Trainer trainer = trainerDAO.findByEmail(user.email());
        if (trainer == null) throw new IllegalArgumentException("Aucun profil formateur n’est associé à ce compte.");
        return trainer;
    }

    private Session ownedSession(int sessionId, int trainerId) throws Exception {
        return sessionDAO.findByTrainer(trainerId, "").stream()
                .filter(session -> session.id() == sessionId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Séance introuvable dans vos cohortes."));
    }

    public record StudentAttendance(int studentId, String matricule, String nom, String prenom, boolean present) {}
    public record AttendanceView(int sessionId, List<StudentAttendance> students) {}
    public record StudentPresence(@Positive int studentId, boolean present) {}
    public record AttendanceUpdate(@Valid List<StudentPresence> students) {}
    public record GradeInput(int id, @Positive int studentId, @jakarta.validation.constraints.NotBlank String matiere,
                             @Min(0) @Max(20) double note, @Positive double coefficient) {}
    public record JustificationDecision(boolean acceptee) {}
}
