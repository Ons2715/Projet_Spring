package tn.fst.autoecole1.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.Voiture;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.utilisateur.ProfilDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.PhotoRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.ProfilRequest;

import java.time.LocalDate;

/** Conversion de l'utilisateur connecté en profil, et des requêtes de profil en entités. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = Textes.class,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UtilisateurMapper {

    /** {@code eleve} et {@code moniteur} peuvent être null. */
    default ProfilDto toProfil(Utilisateur u, Eleve eleve, Moniteur moniteur) {
        Formation formation = moniteur != null && moniteur.getFormation() != null
                ? moniteur.getFormation()
                : eleve == null ? null : eleve.getFormation();
        return toProfil(u, eleve, moniteur, formation);
    }

    // Le frontend lit certains champs sous deux noms (nom/name, telephone/phone, adresse/address).
    @Mapping(target = "id", source = "u.id")
    @Mapping(target = "nom", source = "u.nom")
    @Mapping(target = "name", source = "u.nom")
    @Mapping(target = "firstName", source = "u.nom", qualifiedByName = "prenom")
    @Mapping(target = "lastName", source = "u.nom", qualifiedByName = "nomDeFamille")
    @Mapping(target = "phone", source = "u.telephone")
    @Mapping(target = "address", source = "u.adresse")
    @Mapping(target = "photo", source = "u.photoProfil")
    @Mapping(target = "heuresEffectuees", source = "eleve.heuresEffectuees")
    @Mapping(target = "heuresTotales", source = "eleve.formation.heuresTotales")
    @Mapping(target = "formationNom", source = "formation.nom")
    @Mapping(target = "idFormation", source = "moniteur.formation.id")
    @Mapping(target = "voiture", source = "moniteur.voiture.libelle")
    ProfilDto toProfil(Utilisateur u, Eleve eleve, Moniteur moniteur, Formation formation);

    @Named("prenom")
    static String prenom(String nomComplet) {
        return nomComplet == null ? "" : nomComplet.trim().split("\\s+", 2)[0];
    }

    @Named("nomDeFamille")
    static String nomDeFamille(String nomComplet) {
        if (nomComplet == null) return "";
        String[] noms = nomComplet.trim().split("\\s+", 2);
        return noms.length > 1 ? noms[1] : "";
    }

    /** Nom et email sont ceux vérifiés par le service ; téléphone et adresse absents gardent leur valeur. */
    @BeanMapping(ignoreByDefault = true,
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "nom", source = "nom")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "telephone", source = "request.telephone", qualifiedByName = "sansEspaces")
    @Mapping(target = "adresse", source = "request.adresse", qualifiedByName = "sansEspaces")
    void modifier(ProfilRequest request, String nom, String email, @MappingTarget Utilisateur utilisateur);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "photoProfil", source = "photo")
    void modifier(PhotoRequest request, @MappingTarget Utilisateur utilisateur);

    // ------------------------------------------------------------------ Profils d'un nouveau compte

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "utilisateur", source = "utilisateur")
    @Mapping(target = "formation", source = "formation")
    @Mapping(target = "dateInscription", source = "dateInscription")
    Eleve nouvelEleve(Utilisateur utilisateur, Formation formation, LocalDate dateInscription);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "utilisateur", source = "utilisateur")
    @Mapping(target = "formation", source = "formation")
    @Mapping(target = "voiture", source = "voiture")
    Moniteur nouveauMoniteur(Utilisateur utilisateur, Formation formation, Voiture voiture);

    /** Une formation ou une voiture null n'est pas modifiée. */
    @BeanMapping(ignoreByDefault = true,
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "formation", source = "formation")
    @Mapping(target = "voiture", source = "voiture")
    void modifier(Formation formation, Voiture voiture, @MappingTarget Moniteur moniteur);
}
