package tn.fst.autoecole1.dto.formation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.fst.autoecole1.Entity.Enum.Transmission;
import tn.fst.autoecole1.Entity.Enum.TypePratique;

import java.math.BigDecimal;

/** Formations : catalogue et choix de la formation d'un élève. */
public final class FormationDtos {

    private FormationDtos() { }

    public record FormationDto(
            Integer id,
            String nom,
            BigDecimal prix,
            int heuresTotales,
            Transmission transmission,
            TypePratique typePratique) { }

    public record FormationRequest(
            @NotBlank(message = "Nom obligatoire.") @Size(max = 100, message = "Nom trop long.") String nom,
            @NotNull(message = "Prix obligatoire.") @PositiveOrZero(message = "Prix invalide.") BigDecimal prix,
            @Positive(message = "Nombre d'heures invalide.") Integer heuresTotales,
            @NotNull(message = "Transmission obligatoire.") Transmission transmission,
            @NotNull(message = "Type de pratique obligatoire.") TypePratique typePratique) { }

    public record ChoixFormationRequest(Integer formationId) { }

    public record ChoixFormationDto(String message, Integer eleveId, Integer formationId) { }
}
