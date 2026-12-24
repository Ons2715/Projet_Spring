package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Document;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;

/** Conversion des documents en DTO, et des requêtes en entités. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DocumentMapper {

    @Mapping(target = "utilisateurId", source = "utilisateur.id")
    @Mapping(target = "valideParId", source = "validePar.id")
    DocumentDto toDto(Document document);

    /** Recopie la requête dans l'entité ; un champ facultatif absent garde sa valeur. */
    @Mapping(target = "utilisateur", source = "utilisateur")
    @Mapping(target = "type", source = "request.type")
    @Mapping(target = "nomFichier", source = "request.nomFichier")
    @Mapping(target = "fichierChemin", source = "request.fichierChemin")
    @Mapping(target = "statut", source = "request.statut",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "motifRefus", source = "request.motifRefus")
    @Mapping(target = "dateExpiration", source = "request.dateExpiration")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dateDepot", ignore = true)
    @Mapping(target = "dateValidation", ignore = true)
    @Mapping(target = "validePar", ignore = true)
    void appliquer(DocumentRequest request, Utilisateur utilisateur, @MappingTarget Document document);
}
