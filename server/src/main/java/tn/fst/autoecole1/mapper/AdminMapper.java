package tn.fst.autoecole1.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Enum.TypeAnnulation;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.admin.AdminDtos.AnnulationLigneDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.ExamenHistoriqueDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.ReservationLigneDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.ResumeExamensDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.ResumeSeancesDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.SeanceHistoriqueDto;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Conversion des entités en DTO de l'espace administrateur (comptes, historiques, tableau de bord). */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = Textes.class,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AdminMapper {


    default CompteDto toCompte(Utilisateur u, Eleve eleve, Moniteur moniteur,
                               Collection<Moniteur> tousMoniteurs, long nbReservations,
                               ResumeSeancesDto resumeSeances, ResumeExamensDto resumeExamens) {
        Formation formationEleve = eleve == null ? null : eleve.getFormation();
        Formation formation = moniteur != null && moniteur.getFormation() != null
                ? moniteur.getFormation() : formationEleve;
        return toCompte(u, eleve, moniteur, formation, encadrants(formationEleve, tousMoniteurs),
                nbReservations, resumeSeances, resumeExamens);
    }

    @Mapping(target = "id", source = "u.id")
    @Mapping(target = "nom", source = "u.nom")
    @Mapping(target = "photo", source = "u.photoProfil")
    @Mapping(target = "heuresEffectuees", source = "eleve.heuresEffectuees")
    @Mapping(target = "heuresTotales", source = "eleve.formation.heuresTotales")
    @Mapping(target = "idFormation", source = "formation.id")
    @Mapping(target = "formationNom", source = "formation.nom")
    @Mapping(target = "voiture", source = "moniteur.voiture.libelle")
    @Mapping(target = "encadrePar", source = "encadrePar")
    @Mapping(target = "nbReservations", source = "nbReservations")
    @Mapping(target = "resumeSeances", source = "resumeSeances")
    @Mapping(target = "resumeExamens", source = "resumeExamens")
    CompteDto toCompte(Utilisateur u, Eleve eleve, Moniteur moniteur, Formation formation, String encadrePar,
                       long nbReservations, ResumeSeancesDto resumeSeances, ResumeExamensDto resumeExamens);

    /** Noms des moniteurs de la formation, ou null s'il n'y en a aucun. */
    private static String encadrants(Formation formation, Collection<Moniteur> moniteurs) {
        if (formation == null) return null;
        String noms = moniteurs.stream()
                .filter(mo -> mo.getFormation() != null && formation.getId().equals(mo.getFormation().getId()))
                .map(Moniteur::getUtilisateur)
                .filter(Objects::nonNull)
                .map(Utilisateur::getNom)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        return noms.isBlank() ? null : noms;
    }

    // Les résumés sont des calculs (comptages, sommes) et non des copies de champs : ils restent écrits à la main.

    default ResumeSeancesDto resumeSeances(List<Reservation> seances) {
        return new ResumeSeancesDto(
                seances.size(),
                seances.stream().filter(r -> r.getStatut() == StatutReservation.terminee).count(),
                seances.stream().filter(r -> r.getStatut() == StatutReservation.reservee).count(),
                seances.stream().filter(r -> r.getStatut() != null && r.getStatut().libereCreneau()).count(),
                seances.stream().filter(r -> r.getStatut() == StatutReservation.ABSENT).count(),
                // Heures de conduite : 0 au départ, +1 par heure de séance terminée (une séance de 2 h compte 2).
                seances.stream()
                        .filter(r -> r.getStatut() == StatutReservation.terminee)
                        .mapToInt(Reservation::getDureeMinutes)
                        .sum() / 60.0);
    }

    default ResumeExamensDto resumeExamens(List<InscriptionExamen> examens) {
        return new ResumeExamensDto(
                examens.size(),
                examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.reussie).count(),
                examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.echouee).count(),
                examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.inscrite
                        || i.getStatut() == StatutInscriptionExamen.en_attente).count());
    }

    // ------------------------------------------------------------------ Historiques

    /** Séance de l'historique, avec le détail de son annulation éventuelle ({@code annulation} peut être null). */
    @Mapping(target = "id", source = "r.id")
    @Mapping(target = "dateCreation", source = "r", qualifiedByName = "dateCreation")
    @Mapping(target = "dateSeance", source = "r.dateReservation")
    @Mapping(target = "prix", source = "r.prixSeance")
    @Mapping(target = "eleve", source = "r.eleve.utilisateur.nom")
    @Mapping(target = "moniteur", source = "r.moniteur.utilisateur.nom")
    @Mapping(target = "annulationPar", source = "annulation", qualifiedByName = "annulationPar")
    @Mapping(target = "annulationMotif", source = "annulation.motif")
    @Mapping(target = "montantRembourse", source = "annulation.montantRemboursement")
    SeanceHistoriqueDto toSeanceHistorique(Reservation r, Annulation annulation);

    /** Examen de l'historique ; {@code moniteur} est le moniteur consulté (null pour un candidat). */
    @Mapping(target = "id", source = "i.id")
    @Mapping(target = "type", source = "i.examen.typeExamen")
    @Mapping(target = "dateExamen", source = "i.examen.dateExamen")
    @Mapping(target = "lieu", source = "i.examen.lieu")
    @Mapping(target = "statutExamen", source = "i.examen.statut")
    @Mapping(target = "candidat", source = "i.eleve.utilisateur.nom")
    @Mapping(target = "reponduParCeMoniteur",
            expression = "java(moniteur != null && moniteur.getId().equals(i.getReponduParId()))")
    ExamenHistoriqueDto toExamenHistorique(InscriptionExamen i, Moniteur moniteur);


    @Mapping(target = "dateCreation", source = "r", qualifiedByName = "dateCreation")
    @Mapping(target = "dateSeance", source = "dateReservation")
    @Mapping(target = "prix", source = "prixSeance")
    @Mapping(target = "eleve", source = "eleve.utilisateur.nom")
    @Mapping(target = "moniteur", source = "moniteur.utilisateur.nom")
    ReservationLigneDto toReservationLigne(Reservation r);

    @Mapping(target = "reservationId", source = "reservation.id")
    @Mapping(target = "dateSeance", source = "reservation.dateReservation")
    @Mapping(target = "eleve", source = "reservation.eleve.utilisateur.nom")
    @Mapping(target = "moniteur", source = "reservation.moniteur.utilisateur.nom")
    AnnulationLigneDto toAnnulationLigne(Annulation a);

    /** Anciennes lignes sans date de création : on se rabat sur la date de la séance. */
    @Named("dateCreation")
    static LocalDateTime dateCreation(Reservation r) {
        return r.getDateCreation() != null ? r.getDateCreation() : r.getDateReservation();
    }

    /** Auteur de l'annulation (CANDIDAT / MONITEUR), ou ABSENCE pour une absence signalée. */
    @Named("annulationPar")
    static String annulationPar(Annulation a) {
        if (a == null) return null;
        if (a.getType() == TypeAnnulation.ABSENCE) return "ABSENCE";
        return a.getAnnulePar() == null ? null : a.getAnnulePar().name();
    }

    // ------------------------------------------------------------------ Requête -> compte

    /** {@code compte} contient les valeurs déjà vérifiées par le service. */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "role", source = "compte.role")
    @Mapping(target = "email", source = "compte.email")
    @Mapping(target = "nom", source = "compte.nom")
    @Mapping(target = "telephone", source = "compte.telephone")
    @Mapping(target = "adresse", source = "compte.adresse", qualifiedByName = "sansEspaces", defaultValue = "")
    @Mapping(target = "photoProfil", source = "compte.photo")
    @Mapping(target = "motDePasse", source = "motDePasseHache")
    @Mapping(target = "actif", constant = "true")
    Utilisateur nouveauCompte(CompteRequest compte, String motDePasseHache);

    /** Un champ absent garde sa valeur ; le rôle et le mot de passe ne changent pas ici. */
    @BeanMapping(ignoreByDefault = true,
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "nom", source = "nom")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "telephone", source = "telephone")
    @Mapping(target = "adresse", source = "adresse", qualifiedByName = "sansEspaces")
    @Mapping(target = "photoProfil", source = "photo")
    void modifierCompte(CompteRequest compte, @MappingTarget Utilisateur utilisateur);
}
