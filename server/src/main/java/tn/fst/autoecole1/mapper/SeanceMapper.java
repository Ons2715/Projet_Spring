package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Seance;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceDto;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceRequest;

/** Conversion des séances en DTO, et des requêtes en entités. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SeanceMapper {

    @Mapping(target = "eleveId", source = "eleve.id")
    @Mapping(target = "moniteurId", source = "moniteur.id")
    SeanceDto toDto(Seance seance);

    /** Recopie la requête dans l'entité ; un champ facultatif absent garde sa valeur. */
    @Mapping(target = "eleve", source = "eleve")
    @Mapping(target = "moniteur", source = "moniteur")
    @Mapping(target = "dateLecon", source = "request.dateLecon")
    @Mapping(target = "dureeMinutes", source = "request.dureeMinutes",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "adresseDepart", source = "request.adresseDepart")
    @Mapping(target = "statut", source = "request.statut",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "notesMoniteur", source = "request.notesMoniteur")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dateCreation", ignore = true)
    void appliquer(SeanceRequest request, Eleve eleve, Moniteur moniteur, @MappingTarget Seance seance);
}
