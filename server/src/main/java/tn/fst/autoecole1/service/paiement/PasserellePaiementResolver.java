package tn.fst.autoecole1.service.paiement;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.fst.autoecole1.config.PaiementProperties;

import java.util.List;

/** Sélectionne la passerelle active selon autoecole.paiement.passerelle. */
@Component
@RequiredArgsConstructor
public class PasserellePaiementResolver {

    private final List<PasserellePaiement> passerelles;
    private final PaiementProperties properties;

    /** Passerelle dont le code correspond à la configuration ; erreur si aucune ne correspond. */
    public PasserellePaiement active() {
        String code = properties.getPasserelle();
        return passerelles.stream()
                .filter(passerelle -> passerelle.code().equalsIgnoreCase(code))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Aucune passerelle de paiement nommée '" + code + "' n'est disponible."));
    }
}
