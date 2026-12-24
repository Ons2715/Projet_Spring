package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.dto.moniteur.CandidatDto;
import tn.fst.autoecole1.dto.moniteur.MoniteurAssigneDto;
import tn.fst.autoecole1.repository.EleveRepository.MonitorStudentView;

/** Conversion du moniteur attitré d'un élève, et des candidats d'un moniteur. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MoniteurMapper {

    @Mapping(target = "assigned", constant = "true")
    @Mapping(target = "id", source = "moniteur.id")
    @Mapping(target = "nom", source = "moniteur.utilisateur.nom", qualifiedByName = "nomSansEspaces")
    @Mapping(target = "firstName", expression = "java(\"\")")
    @Mapping(target = "lastName", source = "moniteur.utilisateur.nom", qualifiedByName = "nomSansEspaces")
    @Mapping(target = "telephone", source = "moniteur.utilisateur.telephone")
    @Mapping(target = "phone", source = "moniteur.utilisateur.telephone")
    @Mapping(target = "email", source = "moniteur.utilisateur.email")
    @Mapping(target = "photo", source = "moniteur.utilisateur.photoProfil")
    @Mapping(target = "formationNom", source = "formation.nom")
    @Mapping(target = "formationId", source = "formation.id")
    @Mapping(target = "message", ignore = true)
    MoniteurAssigneDto toAssigne(Moniteur moniteur, Formation formation);

    /** Réponse lorsqu'aucun moniteur n'est attribué ; {@code formationNom} est vide si aucune formation n'est choisie. */
    default MoniteurAssigneDto aucun(String formationNom) {
        String message = formationNom == null || formationNom.isBlank()
                ? "Aucune formation choisie par cet eleve"
                : "Aucun moniteur disponible pour cette formation";
        return new MoniteurAssigneDto(false, null, "", "", "", "", "", "", "", formationNom, null, message);
    }

    @Mapping(target = "heuresConduiteEffectuees", source = "heuresConduiteEffectuees")
    CandidatDto toCandidat(MonitorStudentView eleve, long heuresConduiteEffectuees);

    @Named("nomSansEspaces")
    static String nomSansEspaces(String nom) {
        return nom == null ? "" : nom.trim();
    }
}
