package tn.fst.autoecole1.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tn.fst.autoecole1.config.AnnulationProperties;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class PolitiqueAnnulationTest {

    private PolitiqueAnnulation politique;

    @BeforeEach
    void setUp() {
        politique = new PolitiqueAnnulation(new AnnulationProperties());
    }

    @ParameterizedTest(name = "délai {0} min -> {1} % remboursé")
    @CsvSource({
            "2880, 100",   // 48 h
            "1441, 100",   // 24 h 01
            "1440, 80",    // exactement 24 h : "entre 12 et 24 h"
            "1200, 80",    // 20 h
            "720, 80",     // exactement 12 h
            "719, 50",     // 11 h 59
            "300, 50",     // 5 h
            "1, 50"
    })
    void pourcentageSelonDelai(long minutes, int attendu) {
        assertThat(politique.pourcentageRemboursementCandidat(Duration.ofMinutes(minutes))).isEqualTo(attendu);
    }

    @Test
    void annulationCandidatCinqHeuresAvant_exempleDuCahierDesCharges() {
        var calcul = politique.annulationCandidat(new BigDecimal("30"), Duration.ofHours(5));
        assertThat(calcul.montantRemboursement()).isEqualByComparingTo("15.00");
        assertThat(calcul.fraisAnnulation()).isEqualByComparingTo("15.00");
        assertThat(calcul.indemniteMoniteur()).isEqualByComparingTo("15.00");
        assertThat(calcul.pourcentageFrais()).isEqualTo(50);
    }

    @Test
    void annulationCandidatEntre12Et24h() {
        var calcul = politique.annulationCandidat(new BigDecimal("30.00"), Duration.ofHours(20));
        assertThat(calcul.montantRemboursement()).isEqualByComparingTo("24.00");
        assertThat(calcul.indemniteMoniteur()).isEqualByComparingTo("6.00");
    }

    @Test
    void annulationCandidatPlusDe24h() {
        var calcul = politique.annulationCandidat(new BigDecimal("30.00"), Duration.ofHours(30));
        assertThat(calcul.montantRemboursement()).isEqualByComparingTo("30.00");
        assertThat(calcul.indemniteMoniteur()).isEqualByComparingTo("0.00");
    }

    @Test
    void remboursementPlusFraisEgalToujoursLeMontant_avecArrondi() {
        var calcul = politique.annulationCandidat(new BigDecimal("33.33"), Duration.ofHours(20));
        assertThat(calcul.montantRemboursement()).isEqualByComparingTo("26.66"); // 26.664 -> 26.66
        assertThat(calcul.montantRemboursement().add(calcul.fraisAnnulation())).isEqualByComparingTo("33.33");
    }

    @Test
    void annulationMoniteur_remboursementIntegralSansIndemnite() {
        var calcul = politique.annulationMoniteur(new BigDecimal("30"));
        assertThat(calcul.montantRemboursement()).isEqualByComparingTo("30.00");
        assertThat(calcul.indemniteMoniteur()).isEqualByComparingTo("0.00");
    }

    @Test
    void absence_aucunRemboursementIndemniteTotale() {
        var calcul = politique.absence(new BigDecimal("30"));
        assertThat(calcul.montantRemboursement()).isEqualByComparingTo("0.00");
        assertThat(calcul.indemniteMoniteur()).isEqualByComparingTo("30.00");
    }

    @Test
    void pourcentagesConfigurables() {
        AnnulationProperties properties = new AnnulationProperties();
        properties.setPourcentageRemboursementTardif(30);
        var calcul = new PolitiqueAnnulation(properties).annulationCandidat(new BigDecimal("30"), Duration.ofHours(2));
        assertThat(calcul.montantRemboursement()).isEqualByComparingTo("9.00");
        assertThat(calcul.indemniteMoniteur()).isEqualByComparingTo("21.00");
    }
}
