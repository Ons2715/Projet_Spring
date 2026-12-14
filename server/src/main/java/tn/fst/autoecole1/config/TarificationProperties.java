package tn.fst.autoecole1.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Tarif des séances de conduite (préfixe autoecole.tarif). */
@Component
@ConfigurationProperties(prefix = "autoecole.tarif")
@Getter @Setter
public class TarificationProperties {

    /** Prix d'une heure de conduite en DT. */
    private BigDecimal prixHeureConduite = new BigDecimal("30.00");

    @PostConstruct
    void valider() {
        if (prixHeureConduite == null || prixHeureConduite.signum() < 0) {
            throw new IllegalStateException("autoecole.tarif.prix-heure-conduite doit être positif.");
        }
    }
}
