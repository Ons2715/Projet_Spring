package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen;
import tn.fst.autoecole1.Entity.Examen;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.InscriptionExamenDto;

/** Conversion des sessions et inscriptions d'examen en DTO (à appeler dans une transaction : relations LAZY). */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ExamenMapper {

    @Mapping(target = "placesOccupees", source = "placesOccupees")
    ExamenDto toDto(Examen e, long placesOccupees);

    /** {@code statut} : statut effectif calculé par le service (une demande hors délai apparaît expirée). */
    @Mapping(target = "statut", source = "statut")
    @Mapping(target = "examenId", source = "i.examen.id")
    @Mapping(target = "typeExamen", source = "i.examen.typeExamen")
    @Mapping(target = "dateExamen", source = "i.examen.dateExamen")
    @Mapping(target = "lieu", source = "i.examen.lieu")
    @Mapping(target = "candidatId", source = "i.eleve.utilisateur.id")
    @Mapping(target = "candidatNom", source = "i.eleve.utilisateur.nom")
    @Mapping(target = "candidatTelephone", source = "i.eleve.utilisateur.telephone")
    InscriptionExamenDto toDto(InscriptionExamen i, StatutInscriptionExamen statut);
}
