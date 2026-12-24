package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationRequest;

/** Conversion des formations en DTO, et des requêtes en entités. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface FormationMapper {

    FormationDto toDto(Formation formation);

    /** Recopie la requête dans l'entité ; un champ facultatif absent garde sa valeur. */
    @Mapping(target = "heuresTotales", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    void appliquer(FormationRequest request, @MappingTarget Formation formation);
}
