package tn.fst.autoecole1.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Validation de présence par QR code / code à 6 chiffres (préfixe autoecole.validation). */
@Component
@ConfigurationProperties(prefix = "autoecole.validation")
@Getter @Setter
public class ValidationSeanceProperties {

    /** Validation possible au plus tôt X minutes avant le début de la séance. */
    private int avanceMinutes = 60;

    /** Validation possible au plus tard X minutes après le début de la séance. */
    private int delaiApresMinutes = 720;

    /** Nombre d'échecs tolérés par moniteur sur la fenêtre ci-dessous (anti force brute). */
    private int maxEchecs = 8;

    private int fenetreEchecsMinutes = 15;
}
