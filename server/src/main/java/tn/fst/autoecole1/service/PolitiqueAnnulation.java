package tn.fst.autoecole1.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.fst.autoecole1.config.AnnulationProperties;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

/**
 * Calculs financiers des annulations (BigDecimal, 2 décimales, arrondi HALF_UP).
 * Invariant : montantRemboursement + fraisAnnulation = montantSeance.
 */
@Component
@RequiredArgsConstructor
public class PolitiqueAnnulation {

    private static final BigDecimal CENT = new BigDecimal("100");

    private final AnnulationProperties properties;

    /** Annulation par le candidat : pourcentage selon le délai restant avant la séance. */
    public Calcul annulationCandidat(BigDecimal montantSeance, Duration delai) {
        int pourcentage = pourcentageRemboursementCandidat(delai);
        BigDecimal montant = normaliser(montantSeance);
        BigDecimal rembourse = pourcentage(montant, pourcentage);
        BigDecimal frais = montant.subtract(rembourse);
        // Les frais retenus constituent l'indemnité du moniteur.
        return new Calcul(montant, pourcentage, rembourse, frais, frais);
    }

    /** Annulation par le moniteur : remboursement intégral (configurable), aucune indemnité. */
    public Calcul annulationMoniteur(BigDecimal montantSeance) {
        BigDecimal montant = normaliser(montantSeance);
        int pourcentage = properties.getPourcentageRemboursementAnnulationMoniteur();
        BigDecimal rembourse = pourcentage(montant, pourcentage);
        return new Calcul(montant, pourcentage, rembourse, montant.subtract(rembourse), BigDecimal.ZERO.setScale(2));
    }

    /** Absence du candidat : aucun remboursement, indemnité du moniteur (100 % par défaut). */
    public Calcul absence(BigDecimal montantSeance) {
        BigDecimal montant = normaliser(montantSeance);
        BigDecimal indemnite = pourcentage(montant, properties.getPourcentageIndemniteAbsence());
        return new Calcul(montant, 0, BigDecimal.ZERO.setScale(2), montant, indemnite);
    }

    /**
     * Pourcentage remboursé selon le délai restant : total au-delà du premier seuil, partiel entre les deux
     * seuils, tardif en dessous.
     */
    public int pourcentageRemboursementCandidat(Duration delai) {
        long minutes = delai.toMinutes();
        long seuilTotal = properties.getSeuilRemboursementTotalHeures() * 60L;
        long seuilPartiel = properties.getSeuilRemboursementPartielHeures() * 60L;
        if (minutes > seuilTotal) {
            return properties.getPourcentageRemboursementTotal();
        }
        if (minutes >= seuilPartiel) {
            return properties.getPourcentageRemboursementPartiel();
        }
        return properties.getPourcentageRemboursementTardif();
    }

    /**
     * Le candidat ne peut déplacer sa séance que tant qu'il serait remboursé en totalité : sinon il
     * suffirait de la reporter puis de l'annuler pour échapper aux frais d'annulation tardive.
     */
    public boolean modificationAutorisee(Duration delai) {
        return delai.toMinutes() > properties.getSeuilRemboursementTotalHeures() * 60L;
    }

    /** Nombre d'heures avant la séance en dessous duquel elle ne peut plus être déplacée. */
    public int seuilModificationHeures() {
        return properties.getSeuilRemboursementTotalHeures();
    }

    /** Remplace null par 0 et arrondit le montant à 2 décimales. */
    private static BigDecimal normaliser(BigDecimal montant) {
        return (montant == null ? BigDecimal.ZERO : montant).setScale(2, RoundingMode.HALF_UP);
    }

    /** Calcule ce pourcentage du montant, arrondi à 2 décimales. */
    private static BigDecimal pourcentage(BigDecimal montant, int pourcentage) {
        return montant.multiply(BigDecimal.valueOf(pourcentage)).divide(CENT, 2, RoundingMode.HALF_UP);
    }

    public record Calcul(BigDecimal montantSeance,
                         int pourcentageRemboursement,
                         BigDecimal montantRemboursement,
                         BigDecimal fraisAnnulation,
                         BigDecimal indemniteMoniteur) {

        /** Part retenue : le complément à 100 du pourcentage remboursé. */
        public int pourcentageFrais() {
            return 100 - pourcentageRemboursement;
        }
    }
}
