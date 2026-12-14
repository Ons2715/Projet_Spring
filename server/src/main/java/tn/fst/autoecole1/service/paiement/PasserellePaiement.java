package tn.fst.autoecole1.service.paiement;

import tn.fst.autoecole1.Entity.Enum.MethodePaiement;

import java.math.BigDecimal;

/**
 * Point d'intégration d'une passerelle bancaire. Pour brancher une passerelle réelle :
 * créer un bean implémentant cette interface avec un code() différent de "simulation"
 * et renseigner autoecole.paiement.passerelle avec ce code.
 */
public interface PasserellePaiement {

    /** Code de la passerelle, comparé à autoecole.paiement.passerelle. */
    String code();

    /** true pour la passerelle de test : aucun mouvement d'argent réel. */
    boolean estSimulee();

    /** La passerelle sait-elle rembourser sur ce moyen de paiement ? (ex. pas d'espèces) */
    boolean supporteRemboursement(MethodePaiement methode);

    /** Encaisse un paiement. */
    ResultatPasserelle encaisser(DemandeEncaissement demande);

    /**
     * Rembourse tout ou partie d'un paiement sur le moyen de paiement initial.
     * La clé d'idempotence permet de relancer sans risque de double remboursement.
     */
    ResultatPasserelle rembourser(DemandeRemboursement demande);

    record DemandeEncaissement(BigDecimal montant, MethodePaiement methode, String description) { }

    record DemandeRemboursement(String referencePaiementInitial,
                                MethodePaiement methode,
                                BigDecimal montant,
                                String cleIdempotence) { }
}
