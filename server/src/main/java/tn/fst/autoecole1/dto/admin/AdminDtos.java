package tn.fst.autoecole1.dto.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Objets de réponse de l'espace administrateur (JSON en snake_case, attendu par le frontend). */
public final class AdminDtos {

    private AdminDtos() { }

    /** Les champs propres à un rôle (formation, voiture, résumés...) sont omis du JSON lorsqu'ils sont absents. */
    @JsonNaming(SnakeCaseStrategy.class)
    public record CompteDto(
            Integer id,
            String nom,
            String email,
            String telephone,
            String adresse,
            String photo,
            String role,
            boolean actif,
            LocalDateTime dateCreation,
            long nbReservations,
            @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal heuresEffectuees,
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer idFormation,
            @JsonInclude(JsonInclude.Include.NON_NULL) String formationNom,
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer heuresTotales,
            @JsonInclude(JsonInclude.Include.NON_NULL) String encadrePar,
            @JsonInclude(JsonInclude.Include.NON_NULL) String voiture,
            @JsonInclude(JsonInclude.Include.NON_NULL) ResumeSeancesDto resumeSeances,
            @JsonInclude(JsonInclude.Include.NON_NULL) ResumeExamensDto resumeExamens) { }

    @JsonNaming(SnakeCaseStrategy.class)
    public record ResumeSeancesDto(
            long total,
            long terminees,
            long aVenir,
            long annulees,
            long absences,
            double heuresEffectuees) { }

    @JsonNaming(SnakeCaseStrategy.class)
    public record ResumeExamensDto(
            long total,
            long reussis,
            long echoues,
            long enCours) { }

    /** Les champs d'annulation sont omis du JSON si la séance n'a pas été annulée. */
    @JsonNaming(SnakeCaseStrategy.class)
    public record SeanceHistoriqueDto(
            Integer id,
            LocalDateTime dateCreation,
            LocalDateTime dateSeance,
            int dureeMinutes,
            String statut,
            BigDecimal prix,
            String eleve,
            String moniteur,
            @JsonInclude(JsonInclude.Include.NON_NULL) String annulationPar,
            @JsonInclude(JsonInclude.Include.NON_NULL) String annulationMotif,
            @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal montantRembourse,
            LocalDateTime dateValidation,
            String adresseDepart) { }

    @JsonNaming(SnakeCaseStrategy.class)
    public record ExamenHistoriqueDto(
            Integer id,
            String type,
            LocalDateTime dateExamen,
            String lieu,
            String statutExamen,
            String statut,
            BigDecimal note,
            String remarque,
            String motifRefus,
            String candidat,
            boolean reponduParCeMoniteur) { }

    @JsonNaming(SnakeCaseStrategy.class)
    public record ReservationLigneDto(
            Integer id,
            LocalDateTime dateCreation,
            LocalDateTime dateSeance,
            int dureeMinutes,
            String statut,
            BigDecimal prix,
            String eleve,
            String moniteur) { }

    @JsonNaming(SnakeCaseStrategy.class)
    public record AnnulationLigneDto(
            Integer id,
            Integer reservationId,
            LocalDateTime dateAnnulation,
            LocalDateTime dateSeance,
            String type,
            String annulePar,
            String motif,
            long delaiMinutes,
            BigDecimal montantSeance,
            int pourcentageRemboursement,
            BigDecimal montantRemboursement,
            BigDecimal indemniteMoniteur,
            String eleve,
            String moniteur) { }
}
