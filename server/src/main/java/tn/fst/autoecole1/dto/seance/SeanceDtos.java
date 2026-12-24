package tn.fst.autoecole1.dto.seance;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tn.fst.autoecole1.Entity.Enum.StatutSeance;

import java.time.LocalDateTime;

public final class SeanceDtos {

    private SeanceDtos() { }

    public record SeanceDto(
            Integer id,
            Integer eleveId,
            Integer moniteurId,
            LocalDateTime dateLecon,
            int dureeMinutes,
            String adresseDepart,
            StatutSeance statut,
            String notesMoniteur,
            LocalDateTime dateCreation) { }

    public record SeanceRequest(
            @NotNull(message = "Élève obligatoire.") Integer eleveId,
            @NotNull(message = "Moniteur obligatoire.") Integer moniteurId,
            @NotNull(message = "Date de la séance obligatoire.") LocalDateTime dateLecon,
            @Positive(message = "Durée invalide.") Integer dureeMinutes,
            String adresseDepart,
            StatutSeance statut,
            String notesMoniteur) { }
}
