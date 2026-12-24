package tn.fst.autoecole1.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.CarteRequest;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.CreneauDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.RecuPaiementDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCandidatDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCreeDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationMoniteurDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationRequest;
import tn.fst.autoecole1.repository.ReservationRepository.BookingSlotView;
import tn.fst.autoecole1.service.PaiementSeanceService.CarteBancaire;

import java.time.LocalDateTime;

/** Conversion des réservations en DTO, et des requêtes en réservations (à appeler dans une transaction : relations LAZY). */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReservationMapper {

    @Mapping(target = "dateLecon", source = "dateReservation")
    @Mapping(target = "date", source = "dateReservation", qualifiedByName = "jour")
    @Mapping(target = "time", source = "dateReservation", qualifiedByName = "heure")
    CreneauDto toCreneau(BookingSlotView creneau);

    @Mapping(target = "dateLecon", source = "dateReservation")
    @Mapping(target = "date", source = "dateReservation", qualifiedByName = "jour")
    @Mapping(target = "time", source = "dateReservation", qualifiedByName = "heure")
    @Mapping(target = "note", source = "noteClient")
    @Mapping(target = "moniteurId", source = "moniteur.id")
    @Mapping(target = "moniteurNom", source = "moniteur.utilisateur.nom")
    @Mapping(target = "moniteurTelephone", source = "moniteur.utilisateur.telephone")
    ReservationDto toDto(Reservation r);

    /** Historique du candidat ; {@code dateAnnulation} est null si la séance n'est pas annulée. */
    @Mapping(target = "reservation", source = "r")
    @Mapping(target = "dateAnnulation", source = "dateAnnulation")
    ReservationCandidatDto toCandidat(Reservation r, LocalDateTime dateAnnulation);

    /** Planning du moniteur, avec les coordonnées du candidat. */
    @Mapping(target = "reservation", source = "r")
    @Mapping(target = "eleveId", source = "eleve.id")
    @Mapping(target = "eleveNom", source = "eleve.utilisateur.nom")
    @Mapping(target = "eleveEmail", source = "eleve.utilisateur.email")
    @Mapping(target = "eleveTelephone", source = "eleve.utilisateur.telephone")
    @Mapping(target = "formationNom", source = "eleve.formation.nom")
    ReservationMoniteurDto toMoniteur(Reservation r);

    /** Réservation créée ; {@code recu} peut être null. */
    @Mapping(target = "reservation", source = "r")
    @Mapping(target = "paiement", source = "recu")
    ReservationCreeDto toCreee(Reservation r, RecuPaiementDto recu);

    @Mapping(target = "carte", source = "derniersChiffres", qualifiedByName = "carteMasquee")
    RecuPaiementDto toRecu(Paiement p, String derniersChiffres);

    @Named("jour")
    static String jour(LocalDateTime date) {
        return date == null ? null : date.toLocalDate().toString();
    }

    @Named("heure")
    static String heure(LocalDateTime date) {
        return date == null ? null : date.toLocalTime().toString();
    }

    @Named("carteMasquee")
    static String carteMasquee(String derniersChiffres) {
        return "**** " + derniersChiffres;
    }

    // ------------------------------------------------------------------ Requête -> entité

    /** Nouvelle réservation ; moniteur, début et durée sont ceux vérifiés par le service. */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "eleve", source = "eleve")
    @Mapping(target = "moniteur", source = "moniteur")
    @Mapping(target = "dateReservation", source = "debut")
    @Mapping(target = "dureeMinutes", source = "duree")
    @Mapping(target = "adresseDepart", source = "request.place")
    @Mapping(target = "noteClient", source = "request.note")
    @Mapping(target = "codeValidation", source = "codeValidation")
    @Mapping(target = "statut", constant = "reservee")
    Reservation nouvelle(ReservationRequest request, Eleve eleve, Moniteur moniteur, LocalDateTime debut, int duree,
                         String codeValidation);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "moniteur", source = "moniteur")
    @Mapping(target = "dateReservation", source = "debut")
    @Mapping(target = "dureeMinutes", source = "duree")
    @Mapping(target = "adresseDepart", source = "request.place")
    @Mapping(target = "noteClient", source = "request.note")
    void modifier(ReservationRequest request, Moniteur moniteur, LocalDateTime debut, int duree,
                  @MappingTarget Reservation reservation);

    CarteBancaire toCarte(CarteRequest carte);
}
