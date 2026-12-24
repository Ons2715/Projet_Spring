package tn.fst.autoecole1.dto.reservation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Requêtes et réponses des réservations (réponses en snake_case, attendu par le frontend). */
public final class ReservationDtos {

    private ReservationDtos() { }

    /** Créneau occupé : chaque moniteur a les siens, le client filtre sur son moniteur. */
    @JsonNaming(SnakeCaseStrategy.class)
    public record CreneauDto(
            Integer id,
            LocalDateTime dateLecon,
            String date,
            String time,
            int dureeMinutes,
            String statut,
            Integer moniteurId,
            Integer eleveId) { }

    @JsonNaming(SnakeCaseStrategy.class)
    public record ReservationDto(
            Integer id,
            LocalDateTime dateLecon,
            String date,
            String time,
            int dureeMinutes,
            String statut,
            String adresseDepart,
            String note,
            BigDecimal prixSeance,
            LocalDateTime dateValidation,
            String modeValidation,
            Integer moniteurId,
            String moniteurNom,
            String moniteurTelephone) { }

    /** Historique du candidat : la réservation et sa date d'annulation éventuelle. */
    @JsonNaming(SnakeCaseStrategy.class)
    public record ReservationCandidatDto(
            @JsonUnwrapped ReservationDto reservation,
            LocalDateTime dateAnnulation) { }

    /** Planning du moniteur : la réservation et les coordonnées du candidat. */
    @JsonNaming(SnakeCaseStrategy.class)
    public record ReservationMoniteurDto(
            @JsonUnwrapped ReservationDto reservation,
            Integer eleveId,
            String eleveNom,
            String eleveEmail,
            String eleveTelephone,
            String formationNom) { }

    /** Réservation qui vient d'être créée, avec le reçu du paiement s'il y en a un. */
    public record ReservationCreeDto(
            @JsonUnwrapped ReservationDto reservation,
            @JsonInclude(JsonInclude.Include.NON_NULL) RecuPaiementDto paiement) { }

    public record RecuPaiementDto(
            BigDecimal montant,
            String statut,
            String reference,
            String carte,
            boolean simule) { }

    @JsonNaming(SnakeCaseStrategy.class)
    public record TarifDto(int dureeMinutes, BigDecimal montant) { }

    /** Requêtes ; {@code paiement} est la carte saisie, obligatoire à la création. */
    public record ReservationRequest(
            LocalDate date,
            LocalTime time,
            String duration,
            String place,
            String note,
            CarteRequest paiement) { }

    public record CarteRequest(String titulaire, String numero, String expiration, String cvv) { }

    /** Validation de présence : contenu du QR code du voucher ou code à 6 chiffres. */
    public record ValidationRequest(String qr, String code) { }
}
