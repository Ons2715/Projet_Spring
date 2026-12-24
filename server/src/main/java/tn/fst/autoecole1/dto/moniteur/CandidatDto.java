package tn.fst.autoecole1.dto.moniteur;

import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Candidat affiché dans l'espace du moniteur (JSON en snake_case, attendu par le frontend). */
@JsonNaming(SnakeCaseStrategy.class)
public record CandidatDto(
        Integer id,
        String nom,
        String email,
        String telephone,
        String photo,
        String formationNom,
        BigDecimal heuresEffectuees,
        long heuresConduiteEffectuees,
        Integer heuresTotales,
        LocalDate dateInscription) { }
