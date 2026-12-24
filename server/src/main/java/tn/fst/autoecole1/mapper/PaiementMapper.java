package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.TranchePaiement;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementRequest;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementRequest;

/** Conversion des paiements et des tranches de paiement en DTO, et des requêtes en entités. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaiementMapper {

    @Mapping(target = "trancheId", source = "tranche.id")
    @Mapping(target = "eleveId", source = "eleve.id")
    @Mapping(target = "reservationId", source = "reservation.id")
    PaiementDto toDto(Paiement paiement);

    @Mapping(target = "eleveId", source = "eleve.id")
    TranchePaiementDto toDto(TranchePaiement tranche);

    /** Une entité liée null est effacée ; un champ facultatif absent garde sa valeur. */
    @Mapping(target = "tranche", source = "tranche")
    @Mapping(target = "eleve", source = "eleve")
    @Mapping(target = "reservation", source = "reservation")
    @Mapping(target = "typePaiement", source = "request.typePaiement",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "quantiteHeures", source = "request.quantiteHeures")
    @Mapping(target = "montant", source = "request.montant")
    @Mapping(target = "statut", source = "request.statut",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "methode", source = "request.methode",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "reference", source = "request.reference")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "datePaiement", ignore = true)
    @Mapping(target = "simule", ignore = true)
    void appliquer(PaiementRequest request, TranchePaiement tranche, Eleve eleve, Reservation reservation,
                   @MappingTarget Paiement paiement);

    @Mapping(target = "eleve", source = "eleve")
    @Mapping(target = "numeroTranche", source = "request.numeroTranche")
    @Mapping(target = "montantPrevu", source = "request.montantPrevu")
    @Mapping(target = "dateEcheance", source = "request.dateEcheance")
    @Mapping(target = "statut", source = "request.statut",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dateCreation", ignore = true)
    void appliquer(TranchePaiementRequest request, Eleve eleve, @MappingTarget TranchePaiement tranche);
}
