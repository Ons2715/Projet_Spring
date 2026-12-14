package tn.fst.autoecole1.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuration de la passerelle de paiement (préfixe autoecole.paiement). */
@Component
@ConfigurationProperties(prefix = "autoecole.paiement")
@Getter @Setter
public class PaiementProperties {

    /**
     * Passerelle utilisée : "simulation" (environnement de test, aucun mouvement d'argent réel)
     * ou le code d'une passerelle réelle lorsqu'elle sera intégrée.
     */
    private String passerelle = "simulation";

    /** En simulation uniquement : force l'échec des remboursements (pour tester le statut ECHEC). */
    private boolean simulationEchecRemboursement = false;
}
