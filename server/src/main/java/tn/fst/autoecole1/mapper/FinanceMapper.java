package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Notification;
import tn.fst.autoecole1.Entity.PortefeuilleMoniteur;
import tn.fst.autoecole1.Entity.Remboursement;
import tn.fst.autoecole1.Entity.TransactionPortefeuille;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.Entity.VersementMoniteur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.PortefeuilleDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.TransactionDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.VersementDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.VersementRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Conversion entités -> DTO (à appeler dans une transaction : relations LAZY). */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = Textes.class,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface FinanceMapper {

    @Mapping(target = "annulationId", source = "annulation.id")
    @Mapping(target = "reservationId", source = "annulation.reservation.id")
    @Mapping(target = "paiementId", source = "paiement.id")
    @Mapping(target = "dateSeance", source = "annulation.reservation.dateReservation")
    @Mapping(target = "candidatNom", source = "annulation.reservation.eleve.utilisateur.nom")
    RemboursementDto toDto(Remboursement r);

    /** {@code remboursement} peut être null (annulation sans remboursement). */
    @Mapping(target = "id", source = "a.id")
    @Mapping(target = "reservationId", source = "a.reservation.id")
    @Mapping(target = "dateSeance", source = "a.reservation.dateReservation")
    @Mapping(target = "dureeMinutes", source = "a.reservation.dureeMinutes")
    @Mapping(target = "statutReservation", source = "a.reservation.statut")
    @Mapping(target = "auteurNom", source = "a.auteur.nom")
    @Mapping(target = "candidatId", source = "a.reservation.eleve.id")
    @Mapping(target = "candidatNom", source = "a.reservation.eleve.utilisateur.nom")
    @Mapping(target = "moniteurId", source = "a.reservation.moniteur.id")
    @Mapping(target = "moniteurNom", source = "a.reservation.moniteur.utilisateur.nom")
    @Mapping(target = "remboursement", source = "remboursement")
    AnnulationDto toDto(Annulation a, Remboursement remboursement);

    @Mapping(target = "moniteurId", source = "moniteur.id")
    @Mapping(target = "moniteurNom", source = "moniteur.utilisateur.nom")
    @Mapping(target = "moniteurEmail", source = "moniteur.utilisateur.email")
    PortefeuilleDto toDto(PortefeuilleMoniteur p);

    @Mapping(target = "annulationId", source = "annulation.id")
    @Mapping(target = "reservationId", source = "annulation.reservation.id")
    @Mapping(target = "versementId", source = "versement.id")
    TransactionDto toDto(TransactionPortefeuille t);

    @Mapping(target = "moniteurId", source = "moniteur.id")
    @Mapping(target = "moniteurNom", source = "moniteur.utilisateur.nom")
    @Mapping(target = "enregistreParNom", source = "enregistrePar.nom")
    VersementDto toDto(VersementMoniteur v);

    NotificationDto toDto(Notification n);

    /** Nouveau versement ; montant et référence sont ceux vérifiés par le service. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "moniteur", source = "moniteur")
    @Mapping(target = "montant", source = "montant")
    @Mapping(target = "reference", source = "reference")
    @Mapping(target = "dateVersement", source = "dateVersement")
    @Mapping(target = "enregistrePar", source = "enregistrePar")
    @Mapping(target = "description", source = "request.description", qualifiedByName = "sansEspaces")
    VersementMoniteur nouveauVersement(VersementRequest request, Moniteur moniteur, BigDecimal montant,
                                       String reference, LocalDateTime dateVersement, Utilisateur enregistrePar);
}
