package tn.fst.autoecole1.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Reclamation;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.reclamation.ReclamationDto;
import tn.fst.autoecole1.dto.reclamation.ReclamationRequest;
import tn.fst.autoecole1.dto.reclamation.ReclamationStatutDto;

import java.util.Base64;
import java.util.function.Function;

/** Conversion des réclamations en DTO, et des requêtes en réclamations (à appeler dans une transaction : relations LAZY). */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = Textes.class,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReclamationMapper {

    /** {@code lireFichier} lit le contenu de la pièce jointe à partir de son chemin. */
    @Mapping(target = "utilisateurId", source = "utilisateur.id")
    @Mapping(target = "utilisateurNom", source = "utilisateur.nom")
    @Mapping(target = "utilisateurEmail", source = "utilisateur.email")
    @Mapping(target = "utilisateurTelephone", source = "utilisateur.telephone")
    @Mapping(target = "utilisateurRole", source = "utilisateur.role")
    @Mapping(target = "personneConcerneeId", source = "personneConcernee.id")
    @Mapping(target = "personneConcerneeNom", source = "personneConcernee.nom")
    @Mapping(target = "personneConcerneeEmail", source = "personneConcernee.email")
    @Mapping(target = "personneConcerneeTelephone", source = "personneConcernee.telephone")
    @Mapping(target = "personneConcerneeRole", source = "personneConcernee.role")
    @Mapping(target = "reservationId", source = "reservation.id")
    @Mapping(target = "moniteurNom", source = "reservation.moniteur.utilisateur.nom")
    @Mapping(target = "moniteurTelephone", source = "reservation.moniteur.utilisateur.telephone")
    @Mapping(target = "pieceData", source = "r", qualifiedByName = "pieceData")
    ReclamationDto toDto(Reclamation r, @Context Function<String, byte[]> lireFichier);

    ReclamationStatutDto toStatut(Reclamation r);

    /** Pièce jointe sous forme de data URL, ou null s'il n'y en a pas. */
    @Named("pieceData")
    static String pieceData(Reclamation r, @Context Function<String, byte[]> lireFichier) {
        if (r.getPieceChemin() == null) {
            return null;
        }
        String type = r.getPieceType();
        if (type == null || !type.matches("[A-Za-z0-9.+-]+/[A-Za-z0-9.+-]+")) {
            type = "application/octet-stream";
        }
        return "data:" + type + ";base64,"
                + Base64.getEncoder().encodeToString(lireFichier.apply(r.getPieceChemin()));
    }

    /** Nouvelle réclamation, sans pièce jointe ; {@code reservation} peut être null. */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "utilisateur", source = "auteur")
    @Mapping(target = "reservation", source = "reservation")
    @Mapping(target = "personneConcernee", source = "personneConcernee")
    @Mapping(target = "raison", source = "request.raison", qualifiedByName = "sansEspaces")
    @Mapping(target = "statut", constant = "nouvelle")
    Reclamation nouvelle(ReclamationRequest request, Utilisateur auteur, Reservation reservation,
                         Utilisateur personneConcernee);

    /** {@code chemin} : emplacement du fichier déjà enregistré. */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "pieceNom", source = "request.pieceNom")
    @Mapping(target = "pieceType", source = "request.pieceType")
    @Mapping(target = "pieceChemin", source = "chemin")
    void joindrePiece(ReclamationRequest request, String chemin, @MappingTarget Reclamation reclamation);
}
