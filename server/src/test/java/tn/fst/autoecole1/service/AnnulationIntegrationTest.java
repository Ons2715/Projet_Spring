package tn.fst.autoecole1.service;

import tn.fst.autoecole1.service.Impl.VoucherPdfServiceImpl;
import tn.fst.autoecole1.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.*;
import tn.fst.autoecole1.config.PaiementProperties;
import tn.fst.autoecole1.dto.finance.FinanceDtos.*;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Scénarios de bout en bout sur une base MySQL dédiée aux tests (auto_ecole_test, recréée à chaque exécution).
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/auto_ecole_test?createDatabaseIfNotExist=true",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class AnnulationIntegrationTest {

    /** Horloge pilotable par les tests. */
    static class HorlogeTest extends Clock {
        private Instant instant = Instant.parse("2027-01-10T08:00:00Z");
        void regler(LocalDateTime dateTime) { instant = dateTime.atZone(getZone()).toInstant(); }
        @Override public ZoneId getZone() { return ZoneId.systemDefault(); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }

    @TestConfiguration
    static class Config {
        @Bean @Primary
        HorlogeTest horlogeTest() { return new HorlogeTest(); }
    }

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2027, 1, 10, 8, 0);

    @Autowired HorlogeTest horloge;
    @Autowired MockMvc mvc;
    @Autowired TransactionTemplate tx;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtService jwt;
    @Autowired PaiementProperties paiementProperties;

    @Autowired GestionAnnulationService gestion;
    @Autowired AnnulationService annulationService;
    @Autowired RemboursementService remboursementService;
    @Autowired PortefeuilleService portefeuilleService;
    @Autowired PaiementSeanceService paiementSeanceService;

    @Autowired UtilisateurRepository utilisateurs;
    @Autowired EleveRepository eleves;
    @Autowired MoniteurRepository moniteurs;
    @Autowired FormationRepository formations;
    @Autowired ReservationRepository reservations;
    @Autowired PaiementRepository paiements;
    @Autowired RemboursementRepository remboursements;
    @Autowired AnnulationRepository annulations;
    @Autowired TransactionPortefeuilleRepository transactions;
    @Autowired NotificationRepository notifications;

    private Utilisateur candidat;
    private Utilisateur autreCandidat;
    private Utilisateur moniteurA;
    private Utilisateur moniteurB;
    private Utilisateur admin;

    @BeforeEach
    void setUp() {
        horloge.regler(MAINTENANT);
        paiementProperties.setSimulationEchecRemboursement(false);
        tx.executeWithoutResult(s -> {
            Formation formation = formations.findAll().get(0);
            candidat = creerCandidat(formation);
            autreCandidat = creerCandidat(formation);
            moniteurA = creerMoniteur(formation);
            moniteurB = creerMoniteur(formation);
            admin = creerUtilisateur(Role.admin);
        });
    }

    @AfterEach
    void tearDown() {
        paiementProperties.setSimulationEchecRemboursement(false);
    }

    // ------------------------------------------------------------------ Cas B : candidat

    @Test
    void candidatAnnulePlusDe24hAvant_remboursementTotal_aucuneIndemnite() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(30));

        AnnulationDto a = gestion.annulerParCandidat(candidat, id);

        assertThat(a.montantSeance()).isEqualByComparingTo("30.00");
        assertThat(a.montantRemboursement()).isEqualByComparingTo("30.00");
        assertThat(a.indemniteMoniteur()).isEqualByComparingTo("0.00");
        assertThat(a.statutReservation()).isEqualTo("ANNULEE_PAR_CANDIDAT");
        // le remboursement attend la validation de l'administrateur
        assertThat(a.remboursement().statut()).isEqualTo("EN_ATTENTE");
        assertThat(paiements.findByReservationId(id).orElseThrow().getStatut()).isEqualTo(StatutPaiement.valide);

        RemboursementDto valide = remboursementService.relancer(admin, a.remboursement().id());
        assertThat(valide.statut()).isEqualTo("EFFECTUE");
        assertThat(valide.simule()).isTrue();
        assertThat(valide.referenceTransaction()).startsWith("SIM-RMB-");
        assertThat(solde(moniteurA)).isEqualByComparingTo("0.00");
        assertThat(paiements.findByReservationId(id).orElseThrow().getStatut()).isEqualTo(StatutPaiement.rembourse);
    }

    @Test
    void candidatAnnuleEntre12et24h_80pourcent() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(20));

        ApercuAnnulation apercu = annulationService.apercuCandidat(candidat, id);
        assertThat(apercu.annulable()).isTrue();
        assertThat(apercu.pourcentageRemboursement()).isEqualTo(80);
        assertThat(apercu.montantRemboursement()).isEqualByComparingTo("24.00");
        assertThat(apercu.fraisAnnulation()).isEqualByComparingTo("6.00");

        AnnulationDto a = gestion.annulerParCandidat(candidat, id);
        assertThat(a.montantRemboursement()).isEqualByComparingTo(apercu.montantRemboursement());
        assertThat(a.indemniteMoniteur()).isEqualByComparingTo("6.00");
        assertThat(solde(moniteurA)).isEqualByComparingTo("0.00"); // pas encore validée par l'admin
        annulationService.validerIndemnite(admin, a.id());
        assertThat(solde(moniteurA)).isEqualByComparingTo("6.00");
        // remboursement partiel : le paiement n'est pas totalement remboursé
        assertThat(paiements.findByReservationId(id).orElseThrow().getStatut()).isEqualTo(StatutPaiement.valide);
    }

    @Test
    void candidatAnnuleCinqHeuresAvant_15DT_rembourses_15DT_indemnite() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(5));

        AnnulationDto a = gestion.annulerParCandidat(candidat, id);

        assertThat(a.montantRemboursement()).isEqualByComparingTo("15.00");
        assertThat(a.indemniteMoniteur()).isEqualByComparingTo("15.00");
        assertThat(a.fraisAnnulation()).isEqualByComparingTo("15.00");
        assertThat(a.indemniteValidee()).isFalse();
        assertThat(solde(moniteurA)).isEqualByComparingTo("0.00");
        AnnulationDto validee = annulationService.validerIndemnite(admin, a.id());
        assertThat(validee.indemniteValidee()).isTrue();
        assertThat(solde(moniteurA)).isEqualByComparingTo("15.00");
        assertThatThrownBy(() -> annulationService.validerIndemnite(admin, a.id()))
                .isInstanceOf(BusinessException.class);
        assertThat(solde(moniteurA)).isEqualByComparingTo("15.00");
        assertThat(solde(moniteurB)).isEqualByComparingTo("0.00"); // jamais le mauvais moniteur
        PortefeuilleDetail detail = portefeuilleService.detail(moniteurA.getId());
        assertThat(detail.transactions()).hasSize(1);
        assertThat(detail.transactions().get(0).type()).isEqualTo("CREDIT");
        assertThat(detail.transactions().get(0).reservationId()).isEqualTo(id);
    }

    @Test
    void candidatNePeutPasAnnulerDeuxFois_niEtreRembourseDeuxFois() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(5));
        AnnulationDto premiere = gestion.annulerParCandidat(candidat, id);
        annulationService.validerIndemnite(admin, premiere.id());

        assertThatThrownBy(() -> gestion.annulerParCandidat(candidat, id))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("déjà été annulée");
        assertThat(annulations.findAll().stream().filter(a -> a.getReservation().getId().equals(id)).count())
                .isEqualTo(1);
        assertThat(solde(moniteurA)).isEqualByComparingTo("15.00");
    }

    @Test
    void candidatNePeutPasAnnulerLaReservationDUnAutre() {
        Integer id = reserverEtPayer(autreCandidat, moniteurA, MAINTENANT.plusHours(30));
        assertThatThrownBy(() -> gestion.annulerParCandidat(candidat, id))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("vos propres réservations");
    }

    @Test
    void candidatNePeutPasAnnulerUneSeancePassee() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(2));
        horloge.regler(MAINTENANT.plusHours(3));
        assertThat(annulationService.apercuCandidat(candidat, id).annulable()).isFalse();
        assertThatThrownBy(() -> gestion.annulerParCandidat(candidat, id)).isInstanceOf(BusinessException.class);
    }

    // ------------------------------------------------------------------ Cas A : moniteur

    @Test
    void moniteurAnnule_remboursementIntegral_sansIndemnite_notificationCandidat() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(3));

        AnnulationDto a = gestion.annulerParMoniteur(moniteurA, id, "Panne du véhicule");

        assertThat(a.annulePar()).isEqualTo("MONITEUR");
        assertThat(a.motif()).isEqualTo("Panne du véhicule");
        assertThat(a.statutReservation()).isEqualTo("ANNULEE_PAR_MONITEUR");
        assertThat(a.montantRemboursement()).isEqualByComparingTo("30.00");
        assertThat(a.indemniteMoniteur()).isEqualByComparingTo("0.00");
        assertThat(a.remboursement().statut()).isEqualTo("EN_ATTENTE");
        assertThat(remboursementService.relancer(admin, a.remboursement().id()).statut()).isEqualTo("EFFECTUE");
        assertThat(solde(moniteurA)).isEqualByComparingTo("0.00");
        assertThat(notifications.findTop50ByUtilisateurIdOrderByDateCreationDesc(candidat.getId()))
                .anyMatch(n -> n.getTitre().contains("moniteur"));
    }

    @Test
    void moniteurDoitSaisirUnMotif() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(3));
        assertThatThrownBy(() -> gestion.annulerParMoniteur(moniteurA, id, "   "))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("motif");
        assertThat(reservations.findById(id).orElseThrow().getStatut()).isEqualTo(StatutReservation.reservee);
    }

    @Test
    void moniteurNePeutPasAnnulerUneSeanceQuiNeLuiEstPasAttribuee() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(3));
        assertThatThrownBy(() -> gestion.annulerParMoniteur(moniteurB, id, "Urgence"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("pas attribuée");
    }

    // ------------------------------------------------------------------ Cas C : absence

    @Test
    void absence_uniquementApresLHeurePrevue_puisIndemniteTotale() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(2));

        assertThatThrownBy(() -> gestion.signalerAbsence(moniteurA, id, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("après l'heure prévue");

        horloge.regler(MAINTENANT.plusHours(2).plusMinutes(20));
        AnnulationDto a = gestion.signalerAbsence(moniteurA, id, "Candidat injoignable");

        assertThat(a.type()).isEqualTo("ABSENCE");
        assertThat(a.statutReservation()).isEqualTo("ABSENT");
        assertThat(a.montantRemboursement()).isEqualByComparingTo("0.00");
        assertThat(a.indemniteMoniteur()).isEqualByComparingTo("30.00");
        assertThat(a.remboursement()).isNull();
        assertThat(solde(moniteurA)).isEqualByComparingTo("0.00");
        annulationService.validerIndemnite(admin, a.id());
        assertThat(solde(moniteurA)).isEqualByComparingTo("30.00");
    }

    @Test
    void seanceDepasseeNonSignaleeNEstPasUneAbsence() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(1));
        horloge.regler(MAINTENANT.plusDays(2));
        assertThat(reservations.findById(id).orElseThrow().getStatut()).isEqualTo(StatutReservation.reservee);
        assertThat(solde(moniteurA)).isEqualByComparingTo("0.00");
    }

    // ------------------------------------------------------------------ Remboursements

    @Test
    void remboursementEnEchec_nEstJamaisMarqueEffectue_puisRelance() {
        paiementProperties.setSimulationEchecRemboursement(true);
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(30));

        AnnulationDto a = gestion.annulerParCandidat(candidat, id);
        assertThat(a.remboursement().statut()).isEqualTo("EN_ATTENTE");
        RemboursementDto echec = remboursementService.relancer(admin, a.remboursement().id());
        assertThat(echec.statut()).isEqualTo("ECHEC");
        assertThat(echec.dateRemboursement()).isNull();
        assertThat(a.statutReservation()).isEqualTo("ANNULEE_PAR_CANDIDAT"); // l'annulation reste valide

        paiementProperties.setSimulationEchecRemboursement(false);
        RemboursementDto relance = remboursementService.relancer(admin, a.remboursement().id());
        assertThat(relance.statut()).isEqualTo("EFFECTUE");
        assertThat(relance.tentatives()).isEqualTo(2);

        assertThatThrownBy(() -> remboursementService.relancer(admin, relance.id()))
                .isInstanceOf(BusinessException.class);
        assertThat(remboursements.findAll().stream()
                .filter(r -> r.getAnnulation().getId().equals(a.id())).count()).isEqualTo(1);
    }

    @Test
    void paiementEnEspeces_resteEnAttente_jusquaConfirmationManuelle() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(30));
        tx.executeWithoutResult(s -> paiements.findByReservationId(id).orElseThrow()
                .setMethode(MethodePaiement.especes));

        AnnulationDto a = gestion.annulerParCandidat(candidat, id);
        assertThat(a.remboursement().statut()).isEqualTo("EN_ATTENTE");

        assertThatThrownBy(() -> remboursementService.confirmerManuellement(admin, a.remboursement().id(), " "))
                .isInstanceOf(BusinessException.class);
        RemboursementDto confirme = remboursementService.confirmerManuellement(admin, a.remboursement().id(), "CAISSE-001");
        assertThat(confirme.statut()).isEqualTo("EFFECTUE");
        assertThat(confirme.simule()).isFalse();
        assertThat(confirme.passerelle()).isEqualTo("manuel");
    }

    // ------------------------------------------------------------------ Versements

    @Test
    void versementDiminueLeSolde_etNePeutPasDepasserLeDu() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(2));
        horloge.regler(MAINTENANT.plusHours(3));
        AnnulationDto absence = gestion.signalerAbsence(moniteurA, id, null);
        annulationService.validerIndemnite(admin, absence.id()); // +30

        assertThatThrownBy(() -> portefeuilleService.enregistrerVersement(admin, moniteurA.getId(),
                new VersementRequest(new BigDecimal("30.01"), null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("dépasse");
        assertThatThrownBy(() -> portefeuilleService.enregistrerVersement(admin, moniteurA.getId(),
                new VersementRequest(new BigDecimal("-5"), null, null)))
                .isInstanceOf(BusinessException.class);

        String ref = "VIR-" + UUID.randomUUID();
        portefeuilleService.enregistrerVersement(admin, moniteurA.getId(),
                new VersementRequest(new BigDecimal("20"), ref, "Virement janvier"));

        PortefeuilleDetail detail = portefeuilleService.detail(moniteurA.getId());
        assertThat(detail.portefeuille().soldeDisponible()).isEqualByComparingTo("10.00");
        assertThat(detail.portefeuille().montantTotalVerse()).isEqualByComparingTo("20.00");
        assertThat(detail.portefeuille().montantTotalCredite()).isEqualByComparingTo("30.00");
        assertThat(detail.versements()).hasSize(1);
        assertThat(detail.transactions()).extracting(TransactionDto::type).containsExactly("DEBIT", "CREDIT");
        assertThat(detail.transactions().get(0).soldeApres()).isEqualByComparingTo("10.00");

        assertThatThrownBy(() -> portefeuilleService.enregistrerVersement(admin, moniteurA.getId(),
                new VersementRequest(new BigDecimal("5"), ref, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("référence");
    }

    // ------------------------------------------------------------------ Autorisations HTTP

    @Test
    void autorisationsHttp() throws Exception {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(30));
        String tokenCandidat = jwt.genererJeton(candidat);
        String tokenAutre = jwt.genererJeton(autreCandidat);
        String tokenMoniteurA = jwt.genererJeton(moniteurA);
        String tokenAdmin = jwt.genererJeton(admin);

        mvc.perform(get("/api/annulations/reservations/" + id + "/apercu")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/annulations/reservations/" + id + "/apercu").header("Authorization", "Bearer " + tokenAutre))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/portefeuilles").header("Authorization", "Bearer " + tokenMoniteurA))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/portefeuilles/" + moniteurB.getId()).header("Authorization", "Bearer " + tokenMoniteurA))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/portefeuilles/" + moniteurA.getId() + "/versements")
                        .header("Authorization", "Bearer " + tokenMoniteurA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"montant\": 10}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/annulations").header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isForbidden());

        // Le frontend ne peut pas imposer un montant : il est ignoré, seul le calcul serveur compte.
        mvc.perform(post("/api/annulations/reservations/" + id + "/candidat")
                        .header("Authorization", "Bearer " + tokenCandidat)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"montantRemboursement\": 9999}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.montantRemboursement").value(30.00));

        mvc.perform(get("/api/portefeuilles/me").header("Authorization", "Bearer " + tokenMoniteurA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.portefeuille.moniteurId").value(moniteurA.getId()));
        mvc.perform(get("/api/annulations").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk());
        mvc.perform(get("/api/remboursements/me").header("Authorization", "Bearer " + tokenCandidat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statut").value("EN_ATTENTE"));
    }

    @Test
    void ancienneRouteDeleteAnnuleSansSupprimer() throws Exception {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(5));
        String token = jwt.genererJeton(candidat);

        mvc.perform(delete("/api/bookings/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.montantRemboursement").value(15.00));
        assertThat(reservations.findById(id)).get()
                .extracting(Reservation::getStatut).isEqualTo(StatutReservation.ANNULEE_PAR_CANDIDAT);
    }

    // ------------------------------------------------------------------ Modification par le candidat

    @Test
    void modificationA24hOuMoins_refusee_etLeRemboursementResteReduit() throws Exception {
        LocalDateTime dansDeuxHeures = MAINTENANT.plusHours(2);
        Integer id = reserverEtPayer(candidat, moniteurA, dansDeuxHeures);
        Integer limite = reserverEtPayer(autreCandidat, moniteurB, MAINTENANT.plusHours(24));

        modifier(candidat, id, MAINTENANT.plusDays(7))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("24 h")));
        modifier(autreCandidat, limite, MAINTENANT.plusDays(8)).andExpect(status().isConflict());

        assertThat(reservations.findById(id).orElseThrow().getDateReservation()).isEqualTo(dansDeuxHeures);
        assertThat(gestion.annulerParCandidat(candidat, id).montantRemboursement()).isEqualByComparingTo("15.00");
    }

    @Test
    void modificationPlusDe24hAvant_autorisee() throws Exception {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(24).plusMinutes(1));
        LocalDateTime nouvelleDate = MAINTENANT.plusDays(7);

        modifier(candidat, id, nouvelleDate).andExpect(status().isOk());

        assertThat(reservations.findById(id).orElseThrow().getDateReservation()).isEqualTo(nouvelleDate);
    }

    private org.springframework.test.web.servlet.ResultActions modifier(
            Utilisateur eleve, Integer id, LocalDateTime date) throws Exception {
        return mvc.perform(put("/api/bookings/" + id)
                .header("Authorization", "Bearer " + jwt.genererJeton(eleve))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\":\"" + date.toLocalDate() + "\",\"time\":\"" + date.toLocalTime()
                        + "\",\"duration\":\"1h\"}"));
    }

    // ------------------------------------------------------------------ Validation QR / code

    @Autowired SeanceValidationService validationService;
    @Autowired VoucherPdfService voucherPdfService;

    private String qr(Integer reservationId) {
        return tx.execute(s -> VoucherPdfServiceImpl.qrContent(reservations.findById(reservationId).orElseThrow()));
    }

    private String code(Integer reservationId) {
        return reservations.findById(reservationId).orElseThrow().getCodeValidation();
    }

    @Test
    void validationParQr_termineLaSeanceEtAjouteLesHeures() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusMinutes(30));

        SeanceValidationService.Resultat r = validationService.valider(moniteurA, qr(id), null);

        assertThat(r.mode()).isEqualTo("QR");
        assertThat(r.voucherId()).isEqualTo(VoucherPdfServiceImpl.voucherId(id));
        assertThat(r.heuresEffectuees()).isEqualByComparingTo("1.0");
        tx.executeWithoutResult(s -> {
            Reservation res = reservations.findById(id).orElseThrow();
            assertThat(res.getStatut()).isEqualTo(StatutReservation.terminee);
            assertThat(res.getDateValidation()).isNotNull();
            assertThat(res.getSeance()).isNotNull();
        });

        assertThatThrownBy(() -> validationService.valider(moniteurA, qr(id), null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("déjà été validée");
        // une séance validée ne peut plus être annulée
        assertThatThrownBy(() -> gestion.annulerParCandidat(candidat, id)).isInstanceOf(BusinessException.class);
    }

    @Test
    void validationParCodeSaisi() {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusMinutes(10));
        String c = code(id);
        SeanceValidationService.Resultat r = validationService.valider(moniteurA, null,
                c.substring(0, 3) + " " + c.substring(3));
        assertThat(r.mode()).isEqualTo("CODE");
        assertThat(r.reservationId()).isEqualTo(id);
    }

    @Test
    void validationRefuseeHorsFenetre_autreMoniteur_codeFalsifie_annulee() {
        Integer tot = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(5));
        assertThatThrownBy(() -> validationService.valider(moniteurA, qr(tot), null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Trop tôt");

        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusMinutes(20));
        assertThatThrownBy(() -> validationService.valider(moniteurB, qr(id), null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("autre moniteur");
        String faux = "EduCar validation=" + (code(id).equals("000000") ? "111111" : "000000") + ";reservation=" + id;
        assertThatThrownBy(() -> validationService.valider(moniteurA, faux, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("invalide");
        assertThatThrownBy(() -> validationService.valider(moniteurA, "https://exemple.com", null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("pas un voucher");

        Integer annulee = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusMinutes(40));
        gestion.annulerParCandidat(candidat, annulee);
        assertThatThrownBy(() -> validationService.valider(moniteurA, qr(annulee), null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("annulée");
    }

    @Test
    void tropDEchecs_bloqueTemporairement() {
        for (int i = 0; i < 8; i++) {
            assertThatThrownBy(() -> validationService.valider(moniteurB, "EduCar validation=1;reservation=999999", null))
                    .isInstanceOf(BusinessException.class);
        }
        assertThatThrownBy(() -> validationService.valider(moniteurB, null, "123456"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Trop de tentatives");
        horloge.regler(MAINTENANT.plusMinutes(16));
        assertThatThrownBy(() -> validationService.valider(moniteurB, null, "123456"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Aucune de vos séances");
    }

    @Test
    void validationHttp_reserveeAuMoniteur() throws Exception {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusMinutes(15));
        String body = "{\"code\":\"" + code(id) + "\"}";
        mvc.perform(post("/api/validations").header("Authorization", "Bearer " + jwt.genererJeton(candidat))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/validations").header("Authorization", "Bearer " + jwt.genererJeton(moniteurA))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationId").value(id))
                .andExpect(jsonPath("$.mode").value("CODE"));
    }

    @Test
    void voucherPdfGenere_avecEtSansAnnulation() throws Exception {
        Integer id = reserverEtPayer(candidat, moniteurA, MAINTENANT.plusHours(30));
        byte[] pdf = tx.execute(s -> voucherPdfService.generate(reservations.findById(id).orElseThrow()));
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        java.nio.file.Files.write(java.nio.file.Path.of("target", "voucher-exemple.pdf"), pdf);
        gestion.annulerParCandidat(candidat, id);
        byte[] pdfAnnule = tx.execute(s -> voucherPdfService.generate(reservations.findById(id).orElseThrow()));
        assertThat(new String(pdfAnnule, 0, 5)).isEqualTo("%PDF-");
        java.nio.file.Files.write(java.nio.file.Path.of("target", "voucher-exemple-annule.pdf"), pdfAnnule);
    }

    // ------------------------------------------------------------------ Outils

    private Integer reserverEtPayer(Utilisateur eleveUser, Utilisateur moniteurUser, LocalDateTime date) {
        return tx.execute(s -> {
            Reservation r = new Reservation();
            r.setEleve(eleves.findById(eleveUser.getId()).orElseThrow());
            r.setMoniteur(moniteurs.findById(moniteurUser.getId()).orElseThrow());
            r.setDateReservation(date);
            r.setDureeMinutes(60);
            r.setCodeValidation("123456");
            r = reservations.saveAndFlush(r);
            Paiement p = paiementSeanceService.payerReservation(r);
            assertThat(p.getStatut()).isEqualTo(StatutPaiement.valide);
            assertThat(p.getMontant()).isEqualByComparingTo("30.00");
            return r.getId();
        });
    }

    private BigDecimal solde(Utilisateur moniteur) {
        return portefeuilleService.detail(moniteur.getId()).portefeuille().soldeDisponible();
    }

    private Utilisateur creerUtilisateur(Role role) {
        Utilisateur u = new Utilisateur();
        u.setNom(role.name() + " test");
        u.setEmail(role.name() + "-" + UUID.randomUUID() + "@test.tn");
        u.setTelephone("20000000");
        u.setMotDePasse(passwordEncoder.encode("secret"));
        u.setRole(role);
        return utilisateurs.save(u);
    }

    private Utilisateur creerCandidat(Formation formation) {
        Utilisateur u = creerUtilisateur(Role.eleve);
        Eleve e = new Eleve();
        e.setUtilisateur(u);
        e.setFormation(formation);
        eleves.save(e);
        return u;
    }

    private Utilisateur creerMoniteur(Formation formation) {
        Utilisateur u = creerUtilisateur(Role.moniteur);
        Moniteur m = new Moniteur();
        m.setUtilisateur(u);
        m.setFormation(formation);
        m.setVoiture(Voiture.values()[0]);
        moniteurs.save(m);
        return u;
    }
}