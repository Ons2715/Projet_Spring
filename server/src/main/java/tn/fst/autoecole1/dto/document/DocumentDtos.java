package tn.fst.autoecole1.dto.document;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.fst.autoecole1.Entity.Enum.StatutDocument;
import tn.fst.autoecole1.Entity.Enum.TypeDocument;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class DocumentDtos {

    private DocumentDtos() { }

    public record DocumentDto(
            Integer id,
            Integer utilisateurId,
            TypeDocument type,
            String nomFichier,
            String fichierChemin,
            StatutDocument statut,
            String motifRefus,
            LocalDateTime dateDepot,
            LocalDateTime dateValidation,
            LocalDate dateExpiration,
            Integer valideParId) { }

    public record DocumentRequest(
            @NotNull(message = "Utilisateur obligatoire.") Integer utilisateurId,
            @NotNull(message = "Type de document obligatoire.") TypeDocument type,
            @NotBlank(message = "Nom du fichier obligatoire.") String nomFichier,
            @NotBlank(message = "Chemin du fichier obligatoire.") String fichierChemin,
            StatutDocument statut,
            String motifRefus,
            LocalDate dateExpiration) { }
}
