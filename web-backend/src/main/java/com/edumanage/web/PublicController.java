package com.edumanage.web;

import java.sql.SQLException;
import java.util.List;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.FormationDAO;
import com.edumanage.model.Formation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final FormationDAO formationDAO = new FormationDAO();
    private final CandidatureDAO candidatureDAO = new CandidatureDAO();

    @GetMapping("/formations")
    public List<Formation> formations() throws SQLException {
        return formationDAO.programmes().stream()
                .map(FormationDAO.Programme::formation)
                .toList();
    }

    @PostMapping("/candidatures")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationCreated candidater(@Valid @RequestBody ApplicationRequest input) throws SQLException {
        int id = candidatureDAO.creer(
                input.nom(), input.prenom(), input.email(), input.telephone(), input.formationId());
        return new ApplicationCreated(id, "Votre candidature a bien été enregistrée.");
    }

    public record ApplicationRequest(
            @NotBlank String nom,
            @NotBlank String prenom,
            @NotBlank @Email String email,
            @NotBlank String telephone,
            @Positive int formationId) {}

    public record ApplicationCreated(int id, String message) {}
}
