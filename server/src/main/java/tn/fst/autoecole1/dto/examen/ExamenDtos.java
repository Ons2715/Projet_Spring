package tn.fst.autoecole1.dto.examen;

import tn.fst.autoecole1.Entity.Enum.StatutExamen;
import tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen;
import tn.fst.autoecole1.Entity.Enum.TypeExamen;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Objets de requête/réponse des sessions d'examen et des demandes des candidats. */
public final class ExamenDtos {

    private ExamenDtos() { }

    public record ExamenDto(
            Integer id,
            TypeExamen typeExamen,
            LocalDateTime dateExamen,
            String lieu,
            int capacite,
            long placesOccupees,
            StatutExamen statut,
            LocalDateTime dateCreation) { }

    /** Session de code proposée au candidat ; monStatut = statut de sa propre inscription, sinon null. */
    public record SessionCodeDto(
            Integer id,
            LocalDateTime dateExamen,
            String lieu,
            int capacite,
            long placesRestantes,
            StatutInscriptionExamen monStatut) { }

    public record InscriptionExamenDto(
            Integer id,
            Integer examenId,
            TypeExamen typeExamen,
            LocalDateTime dateExamen,
            String lieu,
            Integer candidatId,
            String candidatNom,
            String candidatTelephone,
            StatutInscriptionExamen statut,
            LocalDateTime dateDemande,
            LocalDateTime dateLimiteReponse,
            LocalDateTime dateReponse,
            String motifRefus,
            BigDecimal note,
            String remarque) { }

    /** Requêtes */
    public record ExamenRequest(
            TypeExamen typeExamen,
            LocalDateTime dateExamen,
            String lieu,
            Integer capacite,
            StatutExamen statut) { }

    public record DemandeRequest(Integer examenId) { }

    public record RefusRequest(String motif) { }

    public record ResultatRequest(StatutInscriptionExamen statut, BigDecimal note, String remarque) { }
}
