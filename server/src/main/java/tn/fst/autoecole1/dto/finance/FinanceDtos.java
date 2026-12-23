package tn.fst.autoecole1.dto.finance;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Objets de réponse/requête de la gestion des annulations, remboursements et portefeuilles. */
public final class FinanceDtos {

    private FinanceDtos() { }

    /** Aperçu affiché au candidat AVANT confirmation : calculé par le serveur. */
    public record ApercuAnnulation(
            Integer reservationId,
            LocalDateTime dateSeance,
            long delaiMinutes,
            boolean annulable,
            String raisonNonAnnulable,
            boolean paiementTrouve,
            BigDecimal montantSeance,
            int pourcentageRemboursement,
            int pourcentageFrais,
            BigDecimal montantRemboursement,
            BigDecimal fraisAnnulation) { }

    public record Politique(
            int seuilRemboursementTotalHeures,
            int seuilRemboursementPartielHeures,
            int pourcentageRemboursementTotal,
            int pourcentageRemboursementPartiel,
            int pourcentageRemboursementTardif,
            int pourcentageRemboursementAnnulationMoniteur,
            int pourcentageIndemniteAbsence,
            BigDecimal prixHeureConduite,
            String passerelle,
            boolean passerelleSimulee) { }

    public record RemboursementDto(
            Integer id,
            Integer annulationId,
            Integer reservationId,
            Integer paiementId,
            LocalDateTime dateSeance,
            String candidatNom,
            BigDecimal montant,
            String statut,
            LocalDateTime dateDemande,
            LocalDateTime dateRemboursement,
            String referenceTransaction,
            String passerelle,
            boolean simule,
            String messagePasserelle,
            int tentatives) { }

    public record AnnulationDto(
            Integer id,
            Integer reservationId,
            LocalDateTime dateSeance,
            int dureeMinutes,
            String statutReservation,
            String type,
            String annulePar,
            String auteurNom,
            String motif,
            LocalDateTime dateAnnulation,
            long delaiMinutes,
            BigDecimal montantSeance,
            int pourcentageRemboursement,
            BigDecimal fraisAnnulation,
            BigDecimal montantRemboursement,
            BigDecimal indemniteMoniteur,
            Integer candidatId,
            String candidatNom,
            Integer moniteurId,
            String moniteurNom,
            RemboursementDto remboursement,
            boolean indemniteValidee) { }

    public record PortefeuilleDto(
            Integer moniteurId,
            String moniteurNom,
            String moniteurEmail,
            BigDecimal soldeDisponible,
            BigDecimal montantTotalCredite,
            BigDecimal montantTotalVerse) { }

    public record TransactionDto(
            Integer id,
            String type,
            BigDecimal montant,
            String description,
            LocalDateTime dateTransaction,
            BigDecimal soldeApres,
            Integer annulationId,
            Integer reservationId,
            Integer versementId) { }

    public record VersementDto(
            Integer id,
            Integer moniteurId,
            String moniteurNom,
            BigDecimal montant,
            LocalDateTime dateVersement,
            String reference,
            String description,
            String enregistreParNom) { }

    public record PortefeuilleDetail(
            PortefeuilleDto portefeuille,
            List<TransactionDto> transactions,
            List<AnnulationDto> indemnites,
            List<VersementDto> versements) { }

    public record NotificationDto(
            Integer id,
            String titre,
            String message,
            Integer reservationId,
            boolean lue,
            LocalDateTime dateCreation) { }

    /** Requêtes */
    public record MotifRequest(String motif) { }

    public record VersementRequest(BigDecimal montant, String reference, String description) { }

    public record ConfirmationManuelleRequest(String referenceTransaction) { }
}
