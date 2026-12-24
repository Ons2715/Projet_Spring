package tn.fst.autoecole1.dto.reclamation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.time.LocalDateTime;

/** Réclamation affichée à l'administrateur (JSON en snake_case, attendu par le frontend). */
@JsonNaming(SnakeCaseStrategy.class)
public record ReclamationDto(
        Integer id,
        String raison,
        String statut,
        LocalDateTime dateCreation,
        String pieceNom,
        Integer utilisateurId,
        String utilisateurNom,
        String utilisateurEmail,
        String utilisateurTelephone,
        String utilisateurRole,
        Integer personneConcerneeId,
        String personneConcerneeNom,
        String personneConcerneeEmail,
        String personneConcerneeTelephone,
        String personneConcerneeRole,
        Integer reservationId,
        @JsonInclude(JsonInclude.Include.NON_NULL) String moniteurNom,
        @JsonInclude(JsonInclude.Include.NON_NULL) String moniteurTelephone,
        @JsonInclude(JsonInclude.Include.NON_NULL) String pieceData) { }
