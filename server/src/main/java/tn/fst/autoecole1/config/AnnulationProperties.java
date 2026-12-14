package tn.fst.autoecole1.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Règles d'annulation configurables (application.properties, préfixe autoecole.annulation).
 * L'indemnité du moniteur pour une annulation candidat = montant payé - montant remboursé.
 */
@Component
@ConfigurationProperties(prefix = "autoecole.annulation")
@Getter @Setter
public class AnnulationProperties {

    /** Au-delà de ce délai (strictement), remboursement "total". */
    private int seuilRemboursementTotalHeures = 24;

    /** À partir de ce délai (inclus) et jusqu'au seuil total, remboursement "partiel". */
    private int seuilRemboursementPartielHeures = 12;

    /** Remboursement candidat si délai > seuil total. */
    private int pourcentageRemboursementTotal = 100;

    /** Remboursement candidat si seuil partiel <= délai <= seuil total. */
    private int pourcentageRemboursementPartiel = 80;

    /** Remboursement candidat si délai < seuil partiel. */
    private int pourcentageRemboursementTardif = 50;

    /** Remboursement candidat lorsque le moniteur annule. */
    private int pourcentageRemboursementAnnulationMoniteur = 100;

    /** Indemnité moniteur (en % du prix) en cas d'absence du candidat. */
    private int pourcentageIndemniteAbsence = 100;

    @PostConstruct
    void valider() {
        verifierPourcentage("pourcentage-remboursement-total", pourcentageRemboursementTotal);
        verifierPourcentage("pourcentage-remboursement-partiel", pourcentageRemboursementPartiel);
        verifierPourcentage("pourcentage-remboursement-tardif", pourcentageRemboursementTardif);
        verifierPourcentage("pourcentage-remboursement-annulation-moniteur", pourcentageRemboursementAnnulationMoniteur);
        verifierPourcentage("pourcentage-indemnite-absence", pourcentageIndemniteAbsence);
        if (seuilRemboursementPartielHeures < 0 || seuilRemboursementTotalHeures <= seuilRemboursementPartielHeures) {
            throw new IllegalStateException(
                    "autoecole.annulation : le seuil total doit être supérieur au seuil partiel (et >= 0).");
        }
    }

    private static void verifierPourcentage(String nom, int valeur) {
        if (valeur < 0 || valeur > 100) {
            throw new IllegalStateException("autoecole.annulation." + nom + " doit être compris entre 0 et 100.");
        }
    }
}
