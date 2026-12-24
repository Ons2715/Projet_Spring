package tn.fst.autoecole1.dto.finance;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import tn.fst.autoecole1.Entity.Enum.MethodePaiement;
import tn.fst.autoecole1.Entity.Enum.StatutPaiement;
import tn.fst.autoecole1.Entity.Enum.StatutTranchePaiement;
import tn.fst.autoecole1.Entity.Enum.TypePaiement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Paiements et tranches de paiement. */
public final class PaiementDtos {

    private PaiementDtos() { }

    public record PaiementDto(
            Integer id,
            Integer trancheId,
            Integer eleveId,
            Integer reservationId,
            TypePaiement typePaiement,
            BigDecimal quantiteHeures,
            BigDecimal montant,
            StatutPaiement statut,
            MethodePaiement methode,
            LocalDateTime datePaiement,
            String reference,
            Boolean simule) { }

    public record PaiementRequest(
            Integer trancheId,
            Integer eleveId,
            Integer reservationId,
            TypePaiement typePaiement,
            BigDecimal quantiteHeures,
            @NotNull(message = "Montant obligatoire.") @PositiveOrZero(message = "Montant invalide.") BigDecimal montant,
            StatutPaiement statut,
            MethodePaiement methode,
            String reference) { }

    public record TranchePaiementDto(
            Integer id,
            Integer eleveId,
            int numeroTranche,
            BigDecimal montantPrevu,
            LocalDate dateEcheance,
            StatutTranchePaiement statut,
            LocalDateTime dateCreation) { }

    public record TranchePaiementRequest(
            @NotNull(message = "Élève obligatoire.") Integer eleveId,
            @NotNull(message = "Numéro de tranche obligatoire.") @Positive(message = "Numéro de tranche invalide.") Integer numeroTranche,
            @NotNull(message = "Montant obligatoire.") @PositiveOrZero(message = "Montant invalide.") BigDecimal montantPrevu,
            LocalDate dateEcheance,
            StatutTranchePaiement statut) { }
}
