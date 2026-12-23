package tn.fst.autoecole1.service;

import tn.fst.autoecole1.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.*;
import tn.fst.autoecole1.config.SchemaMigrationRunner;
import tn.fst.autoecole1.dto.examen.ExamenDtos.*;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.*;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Demandes d'examen du code, sur la base MySQL dédiée aux tests (auto_ecole_test, recréée à chaque exécution).
 * L'horloge est fixe ; la tâche planifiée est repoussée et appelée explicitement.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/auto_ecole_test?createDatabaseIfNotExist=true",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "autoecole.examen.expiration-intervalle-ms=86400000"
})
@AutoConfigureMockMvc
class DemandeExamenIntegrationTest {

    /** Horloge figée, que les tests avancent explicitement. */
    static class HorlogeTest extends Clock {
        private volatile Clock fixe = Clock.systemDefaultZone();
        void regler(LocalDateTime date) {
            fixe = Clock.fixed(date.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }
        @Override public ZoneId getZone() { return fixe.getZone(); }
        @Override public Clock withZone(ZoneId zone) { return fixe.withZone(zone); }
        @Override public Instant instant() { return fixe.instant(); }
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
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtService jwt;
    @Autowired SchemaMigrationRunner migration;

    @Autowired InscriptionExamenService service;
    @Autowired ExamenService examenService;
    @Autowired ExpirationDemandesExamenTask tache;

    @Autowired UtilisateurRepository utilisateurs;
    @Autowired EleveRepository eleves;
    @Autowired ExamenRepository examens;
    @Autowired InscriptionExamenRepository inscriptions;
    @Autowired NotificationRepository notifications;

    private Utilisateur candidat;
    private Utilisateur autreCandidat;
    private Utilisateur moniteur;
    private Utilisateur admin;

    @BeforeEach
    void setUp() {
        horloge.regler(MAINTENANT);
        tx.executeWithoutResult(s -> {
            inscriptions.deleteAllInBatch();
            examens.deleteAllInBatch();
            candidat = creerCandidat();
            autreCandidat = creerCandidat();
            moniteur = creerUtilisateur(Role.moniteur);
            admin = creerUtilisateur(Role.admin);
        });
    }

    // ------------------------------------------------------------------ Sessions visibles

    @Test
    void seulesLesSessionsDeCodeFuturesEtProgrammeesSontProposees_avecLesPlacesRestantes() {
        Integer visible = session(MAINTENANT.plusDays(5), 3);
        creerExamen(TypeExamen.conduite, MAINTENANT.plusDays(5), 3, StatutExamen.programme);
        creerExamen(TypeExamen.code, MAINTENANT.minusDays(1), 3, StatutExamen.programme);
        creerExamen(TypeExamen.code, MAINTENANT.plusDays(5), 3, StatutExamen.annule);
        service.demander(autreCandidat, visible);

        List<SessionCodeDto> proposees = service.sessionsCode(candidat);

        assertThat(proposees).extracting(SessionCodeDto::id).containsExactly(visible);
        assertThat(proposees.get(0).placesRestantes()).isEqualTo(2);
        assertThat(proposees.get(0).monStatut()).isNull();
        assertThat(service.sessionsCode(autreCandidat).get(0).monStatut())
                .isEqualTo(StatutInscriptionExamen.en_attente);
    }

    @Test
    void demandeRefuseeSurUneSessionNonOuverte() {
        Integer conduite = creerExamen(TypeExamen.conduite, MAINTENANT.plusDays(5), 3, StatutExamen.programme);
        Integer passee = creerExamen(TypeExamen.code, MAINTENANT.minusHours(1), 3, StatutExamen.programme);
        Integer annulee = creerExamen(TypeExamen.code, MAINTENANT.plusDays(5), 3, StatutExamen.annule);
        for (Integer id : List.of(conduite, passee, annulee)) {
            refuse(() -> service.demander(candidat, id), "pas ouverte");
        }
        refuse(() -> service.demander(candidat, 999_999), "introuvable");
        refuse(() -> service.demander(candidat, null), "choisir une session");
    }

    // ------------------------------------------------------------------ Limite des 24 h

    @Test
    void dateLimite_24hApresLaDemande() {
        InscriptionExamenDto d = service.demander(candidat, session(MAINTENANT.plusDays(5), 1));
        assertThat(d.statut()).isEqualTo(StatutInscriptionExamen.en_attente);
        assertThat(d.dateDemande()).isEqualTo(MAINTENANT);
        assertThat(d.dateLimiteReponse()).isEqualTo(MAINTENANT.plusHours(24));
    }

    @Test
    void dateLimite_neDepassePasLaDateDeLExamen() {
        InscriptionExamenDto d = service.demander(candidat, session(MAINTENANT.plusHours(6), 1));
        assertThat(d.dateLimiteReponse()).isEqualTo(MAINTENANT.plusHours(6));
    }

    @Test
    void confirmationPossibleJusquALaLimiteIncluse() {
        Integer id = service.demander(candidat, session(MAINTENANT.plusDays(5), 1)).id();
        horloge.regler(MAINTENANT.plusHours(24));
        tache.expirerDemandes();

        assertThat(service.confirmer(moniteur, id).statut()).isEqualTo(StatutInscriptionExamen.inscrite);
        assertThat(inscriptions.findById(id).orElseThrow().getReponduParId()).isEqualTo(moniteur.getId());
        assertThat(titres(candidat)).containsExactly("Examen du code confirmé");
    }

    @Test
    void apresLaLimite_nonConfirmable_memeAvantLePassageDeLaTache() {
        Integer id = service.demander(candidat, session(MAINTENANT.plusDays(5), 1)).id();
        horloge.regler(MAINTENANT.plusHours(24).plusSeconds(1));

        refuse(() -> service.confirmer(admin, id), "délai de réponse est dépassé");
        refuse(() -> service.refuser(admin, id, "Trop tard"), "délai de réponse est dépassé");
        assertThat(service.demandesEnAttente()).isEmpty();
        assertThat(service.duCandidat(candidat).get(0).statut()).isEqualTo(StatutInscriptionExamen.expiree);
        assertThat(statut(id)).isEqualTo(StatutInscriptionExamen.en_attente); // en base : la tâche n'est pas passée

        tache.expirerDemandes();
        tache.expirerDemandes(); // second passage sans effet
        assertThat(statut(id)).isEqualTo(StatutInscriptionExamen.expiree);
        assertThat(titres(candidat)).containsExactly("Demande d'examen expirée");
        refuse(() -> service.confirmer(admin, id), "a expiré");
    }

    // ------------------------------------------------------------------ Capacité

    @Test
    void sessionComplete_enAttenteEtInscriteOccupentUnePlace() {
        Integer examen = session(MAINTENANT.plusDays(5), 1);
        Integer id = service.demander(candidat, examen).id();
        refuse(() -> service.demander(autreCandidat, examen), "complète");
        service.confirmer(admin, id);
        refuse(() -> service.demander(autreCandidat, examen), "complète");
    }

    @Test
    void refusEtExpirationLiberentLaPlace() {
        Integer examen = session(MAINTENANT.plusDays(5), 1);
        service.refuser(admin, service.demander(candidat, examen).id(), "Dossier incomplet");
        service.demander(autreCandidat, examen);

        horloge.regler(MAINTENANT.plusHours(25)); // la tâche n'est pas encore passée
        Utilisateur troisieme = tx.execute(s -> creerCandidat());
        assertThat(service.demander(troisieme, examen).statut()).isEqualTo(StatutInscriptionExamen.en_attente);
    }

    @Test
    void demandesSimultaneesSurLaDernierePlace_uneSeuleAcceptee() throws Exception {
        for (int essai = 0; essai < 5; essai++) {
            Integer examen = session(MAINTENANT.plusDays(5), 2);
            List<Utilisateur> candidats = tx.execute(s -> {
                List<Utilisateur> liste = new ArrayList<>();
                for (int i = 0; i < 8; i++) liste.add(creerCandidat());
                return liste;
            });
            List<Callable<Object>> appels = new ArrayList<>();
            candidats.forEach(c -> appels.add(() -> service.demander(c, examen)));

            assertThat(reussites(appels)).isEqualTo(2);
            assertThat(inscriptions.countByExamenId(examen)).isEqualTo(2);
        }
    }

    // ------------------------------------------------------------------ Double demande

    @Test
    void uneSeuleDemandeEnAttente_etPasDeNouvelleDemandeUneFoisInscrit() {
        Integer a = session(MAINTENANT.plusDays(5), 3);
        Integer b = session(MAINTENANT.plusDays(6), 3);
        Integer id = service.demander(candidat, a).id();
        refuse(() -> service.demander(candidat, a), "déjà une demande");
        refuse(() -> service.demander(candidat, b), "déjà une demande");

        service.confirmer(admin, id);
        refuse(() -> service.demander(candidat, b), "inscription confirmée");
    }

    @Test
    void doubleClicSurDeuxSessions_uneSeuleDemandeCreee() throws Exception {
        for (int essai = 0; essai < 5; essai++) {
            Utilisateur c = tx.execute(s -> creerCandidat());
            Integer a = session(MAINTENANT.plusDays(5), 3);
            Integer b = session(MAINTENANT.plusDays(6), 3);
            assertThat(reussites(List.of(
                    () -> service.demander(c, a), () -> service.demander(c, b),
                    () -> service.demander(c, a), () -> service.demander(c, b)))).isEqualTo(1);
            assertThat(inscriptions.findByEleveId(c.getId())).hasSize(1);
        }
    }

    @Test
    void codeDejaReussi_plusDeDemande_maisPossibleApresUnEchec() {
        Integer a = session(MAINTENANT.plusDays(2), 3);
        Integer b = session(MAINTENANT.plusDays(20), 3);
        Integer id = service.demander(candidat, a).id();
        Integer idAutre = service.demander(autreCandidat, a).id();
        refuse(() -> service.enregistrerResultat(id, resultat(StatutInscriptionExamen.reussie)), "inscription confirmée");
        service.confirmer(admin, id);
        service.confirmer(admin, idAutre);
        refuse(() -> service.enregistrerResultat(id, resultat(StatutInscriptionExamen.reussie)), "après le début");

        horloge.regler(MAINTENANT.plusDays(3));
        refuse(() -> service.enregistrerResultat(id, resultat(StatutInscriptionExamen.inscrite)), "Le résultat doit");
        service.enregistrerResultat(id, resultat(StatutInscriptionExamen.reussie));
        service.enregistrerResultat(idAutre, resultat(StatutInscriptionExamen.echouee));

        refuse(() -> service.demander(candidat, b), "déjà réussi");
        assertThat(service.demander(autreCandidat, b).statut()).isEqualTo(StatutInscriptionExamen.en_attente);
    }

    // ------------------------------------------------------------------ Refus / nouvelle demande

    @Test
    void motifObligatoirePourRefuser() {
        Integer id = service.demander(candidat, session(MAINTENANT.plusDays(5), 1)).id();
        refuse(() -> service.refuser(moniteur, id, null), "motif");
        refuse(() -> service.refuser(moniteur, id, "   "), "motif");
        refuse(() -> service.refuser(moniteur, id, "x".repeat(1001)), "1000");
        assertThat(statut(id)).isEqualTo(StatutInscriptionExamen.en_attente);
    }

    @Test
    void apresUnRefus_autreSessionUniquement() {
        Integer a = session(MAINTENANT.plusDays(5), 3);
        Integer b = session(MAINTENANT.plusDays(6), 3);
        Integer id = service.demander(candidat, a).id();
        assertThat(service.refuser(moniteur, id, " Dossier incomplet ").motifRefus()).isEqualTo("Dossier incomplet");

        assertThat(notifications.findTop50ByUtilisateurIdOrderByDateCreationDesc(candidat.getId()))
                .singleElement().satisfies(n -> assertThat(n.getMessage()).contains("Dossier incomplet"));
        refuse(() -> service.confirmer(admin, id), "déjà été traitée");
        refuse(() -> service.demander(candidat, a), "Choisissez une autre session");
        assertThat(service.demander(candidat, b).statut()).isEqualTo(StatutInscriptionExamen.en_attente);
    }

    @Test
    void apresUneExpiration_memeSession_laLigneEstReutilisee() {
        Integer examen = session(MAINTENANT.plusDays(5), 1);
        Integer id = service.demander(candidat, examen).id();
        LocalDateTime apres = MAINTENANT.plusHours(30);
        horloge.regler(apres); // sans passage de la tâche : la demande expire au moment de la nouvelle

        InscriptionExamenDto nouvelle = service.demander(candidat, examen);

        assertThat(nouvelle.id()).isEqualTo(id);
        assertThat(nouvelle.dateLimiteReponse()).isEqualTo(apres.plusHours(24));
        assertThat(inscriptions.countByExamenId(examen)).isEqualTo(1);
        assertThat(titres(candidat)).containsExactly("Demande d'examen expirée");
        assertThat(service.confirmer(admin, id).statut()).isEqualTo(StatutInscriptionExamen.inscrite);
    }

    @Test
    void apresUneExpiration_memeSessionImpossibleSiCompleteEntreTemps() {
        Integer examen = session(MAINTENANT.plusDays(5), 1);
        service.demander(candidat, examen);
        horloge.regler(MAINTENANT.plusHours(30));
        tache.expirerDemandes();
        service.demander(autreCandidat, examen);
        refuse(() -> service.demander(candidat, examen), "complète");
    }

    // ------------------------------------------------------------------ Réponse contre expiration

    @Test
    void confirmationEnCours_lExpirationAttendPuisNeFaitRien() throws Exception {
        Integer id = service.demander(candidat, session(MAINTENANT.plusDays(5), 1)).id();
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Boolean> expiration = tx.execute(s -> {
                service.confirmer(admin, id); // verrou conservé jusqu'à la fin de cette transaction
                horloge.regler(MAINTENANT.plusHours(25));
                Future<Boolean> f = pool.submit(() -> service.expirer(id));
                assertThatThrownBy(() -> f.get(700, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                return f;
            });
            assertThat(expiration.get(20, TimeUnit.SECONDS)).isFalse();
        } finally {
            pool.shutdownNow();
        }
        assertThat(statut(id)).isEqualTo(StatutInscriptionExamen.inscrite);
        assertThat(titres(candidat)).containsExactly("Examen du code confirmé");
    }

    @Test
    void expirationEnCours_laConfirmationAttendPuisEstRefusee() throws Exception {
        Integer id = service.demander(candidat, session(MAINTENANT.plusDays(5), 1)).id();
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            horloge.regler(MAINTENANT.plusHours(25));
            Future<?> confirmation = tx.execute(s -> {
                assertThat(service.expirer(id)).isTrue();
                horloge.regler(MAINTENANT.plusHours(24)); // le délai seul ne suffit pas à refuser : c'est le statut
                Future<?> f = pool.submit(() -> service.confirmer(admin, id));
                assertThatThrownBy(() -> f.get(700, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                return f;
            });
            assertThatThrownBy(() -> confirmation.get(20, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(BusinessException.class).hasMessageContaining("expiré");
        } finally {
            pool.shutdownNow();
        }
        assertThat(statut(id)).isEqualTo(StatutInscriptionExamen.expiree);
        assertThat(titres(candidat)).containsExactly("Demande d'examen expirée");
    }

    @Test
    void deuxReponsesSimultanees_uneSeulePriseEnCompte() throws Exception {
        Integer id = service.demander(candidat, session(MAINTENANT.plusDays(5), 1)).id();
        assertThat(reussites(List.of(
                () -> service.confirmer(admin, id),
                () -> service.refuser(moniteur, id, "Indisponible")))).isEqualTo(1);
        assertThat(titres(candidat)).hasSize(1);
    }

    // ------------------------------------------------------------------ Sessions (admin)

    @Test
    void modificationDeSession_capaciteDatesEtSuppression() {
        Integer examen = session(MAINTENANT.plusDays(5), 2);
        Integer id = service.demander(candidat, examen).id();
        service.demander(autreCandidat, examen);

        refuse(() -> examenService.modifier(examen, requete(MAINTENANT.plusDays(5), 1)), "capacité");
        refuse(() -> examenService.modifier(examen, requete(MAINTENANT.minusDays(1), 2)), "futur");
        refuse(() -> examenService.supprimer(examen), "inscriptions");

        examenService.modifier(examen, requete(MAINTENANT.plusHours(4), 2));
        assertThat(inscriptions.findById(id).orElseThrow().getDateLimiteReponse()).isEqualTo(MAINTENANT.plusHours(4));
        examenService.modifier(examen, requete(MAINTENANT.plusDays(8), 2));
        assertThat(inscriptions.findById(id).orElseThrow().getDateLimiteReponse()).isEqualTo(MAINTENANT.plusHours(24));

        Integer vide = session(MAINTENANT.plusDays(5), 2);
        examenService.supprimer(vide);
        assertThat(examens.existsById(vide)).isFalse();
    }

    // ------------------------------------------------------------------ HTTP : rôles et messages

    @Test
    void roles_demandeReserveeALEleve_reponseReserveeAAdminEtMoniteur() throws Exception {
        Integer examen = session(MAINTENANT.plusDays(5), 3);
        String demande = "{\"examenId\": " + examen + ", \"eleveId\": " + autreCandidat.getId() + "}";

        mvc.perform(json(post("/api/exam-registrations"), null, demande)).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/exam-registrations"), moniteur, demande)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/exam-registrations"), admin, demande)).andExpect(status().isForbidden());
        // L'eleveId envoyé par le client est ignoré : seul le token compte.
        mvc.perform(json(post("/api/exam-registrations"), candidat, demande))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.candidatId").value(candidat.getId()))
                .andExpect(jsonPath("$.statut").value("en_attente"));
        Integer id = inscriptions.findByEleveId(candidat.getId()).get(0).getId();
        assertThat(inscriptions.findByEleveId(autreCandidat.getId())).isEmpty();

        String base = "/api/exam-registrations/" + id;
        mvc.perform(json(get("/api/exam-registrations/en-attente"), candidat, null)).andExpect(status().isForbidden());
        mvc.perform(json(patch(base + "/confirmer"), candidat, "{}")).andExpect(status().isForbidden());
        mvc.perform(json(patch(base + "/refuser"), candidat, "{\"motif\":\"x\"}")).andExpect(status().isForbidden());
        mvc.perform(json(patch(base + "/confirmer"), null, "{}")).andExpect(status().isUnauthorized());
        mvc.perform(json(patch(base + "/resultat"), moniteur, "{\"statut\":\"reussie\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(json(get("/api/exam-registrations/en-attente"), moniteur, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].dateLimiteReponse").value("2027-01-11T08:00:00"));
        mvc.perform(json(patch(base + "/refuser"), moniteur, "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Le motif du refus est obligatoire."));
        mvc.perform(json(patch(base + "/confirmer"), admin, "{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("inscrite"));
        mvc.perform(json(patch(base + "/confirmer"), moniteur, "{}")).andExpect(status().isConflict());
    }

    @Test
    void anciennesRoutesCrudDesInscriptionsSupprimees() throws Exception {
        Integer examen = session(MAINTENANT.plusDays(5), 3);
        Integer id = service.demander(candidat, examen).id();
        for (MockHttpServletRequestBuilder requete : List.of(
                put("/api/exam-registrations/" + id), delete("/api/exam-registrations/" + id),
                get("/api/exam-registrations"))) {
            int code = mvc.perform(json(requete, candidat, "{\"statut\":\"inscrite\"}"))
                    .andReturn().getResponse().getStatus();
            assertThat(code).isIn(404, 405);
        }
        assertThat(statut(id)).isEqualTo(StatutInscriptionExamen.en_attente);
    }

    @Test
    void ecritureDesSessionsReserveeALAdmin() throws Exception {
        Integer examen = session(MAINTENANT.plusDays(5), 3);
        String corps = "{\"typeExamen\":\"code\",\"dateExamen\":\"2027-02-01T09:00\",\"lieu\":\"Ariana\",\"capacite\":4}";
        for (Utilisateur u : new Utilisateur[]{candidat, moniteur}) {
            mvc.perform(json(post("/api/exams"), u, corps)).andExpect(status().isForbidden());
            mvc.perform(json(put("/api/exams/" + examen), u, corps)).andExpect(status().isForbidden());
            mvc.perform(json(delete("/api/exams/" + examen), u, null)).andExpect(status().isForbidden());
        }
        mvc.perform(json(post("/api/exams"), null, corps)).andExpect(status().isUnauthorized());

        mvc.perform(json(post("/api/exams"), admin, corps)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("programme"));
        mvc.perform(json(put("/api/exams/" + examen), admin, corps)).andExpect(status().isOk())
                .andExpect(jsonPath("$.lieu").value("Ariana"));
        mvc.perform(json(delete("/api/exams/" + examen), admin, null)).andExpect(status().isNoContent());
        mvc.perform(json(post("/api/exams"), admin, corps.replace("\"capacite\":4", "\"capacite\":0")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
    }

    // ------------------------------------------------------------------ Migration

    @Test
    void migration_depuisLAncienSchema_conserveLesDonnees_etEstIdempotente() {
        Integer examen = session(MAINTENANT.plusDays(5), 3);
        String table = "inscriptions_examens";
        for (String colonne : List.of("date_demande", "date_limite_reponse", "date_reponse", "motif_refus", "repondu_par_id")) {
            jdbc.execute("ALTER TABLE " + table + " DROP COLUMN " + colonne);
        }
        jdbc.execute("ALTER TABLE " + table + " MODIFY COLUMN statut "
                + "ENUM('inscrite','presente','absente','reussie','echouee') NOT NULL DEFAULT 'inscrite'");
        jdbc.update("INSERT INTO " + table + " (eleve_id, examen_id, statut, date_inscription) VALUES (?, ?, 'reussie', NOW())",
                candidat.getId(), examen);

        migration.run(null);
        migration.run(null);

        assertThat(jdbc.queryForObject("SELECT COLUMN_TYPE FROM information_schema.columns WHERE table_schema = DATABASE() "
                + "AND table_name = ? AND column_name = 'statut'", String.class, table)).isEqualToIgnoringCase("varchar(30)");
        assertThat(inscriptions.findByEleveId(candidat.getId())).singleElement()
                .extracting(InscriptionExamen::getStatut).isEqualTo(StatutInscriptionExamen.reussie);
        refuse(() -> service.demander(candidat, session(MAINTENANT.plusDays(6), 1)), "déjà réussi");
        assertThat(service.demander(autreCandidat, examen).statut()).isEqualTo(StatutInscriptionExamen.en_attente);
    }

    // ------------------------------------------------------------------ Outils

    private static void refuse(org.assertj.core.api.ThrowableAssert.ThrowingCallable appel, String message) {
        assertThatThrownBy(appel).isInstanceOf(BusinessException.class).hasMessageContaining(message);
    }

    /** Lance les appels en même temps ; seules des BusinessException sont admises comme échec. */
    private static int reussites(List<Callable<Object>> appels) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(appels.size());
        CountDownLatch depart = new CountDownLatch(1);
        try {
            List<Future<Object>> resultats = new ArrayList<>();
            for (Callable<Object> appel : appels) {
                resultats.add(pool.submit(() -> { depart.await(); return appel.call(); }));
            }
            depart.countDown();
            int ok = 0;
            for (Future<Object> r : resultats) {
                try {
                    r.get(30, TimeUnit.SECONDS);
                    ok++;
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(BusinessException.class);
                }
            }
            return ok;
        } finally {
            pool.shutdownNow();
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requete, Utilisateur u, String corps) {
        if (u != null) {
            requete.header("Authorization", "Bearer " + jwt.genererJeton(u));
        }
        return corps == null ? requete : requete.contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    private static ResultatRequest resultat(StatutInscriptionExamen statut) {
        return new ResultatRequest(statut, null, null);
    }

    private static ExamenRequest requete(LocalDateTime date, int capacite) {
        return new ExamenRequest(TypeExamen.code, date, "Tunis", capacite, null);
    }

    private StatutInscriptionExamen statut(Integer id) {
        return inscriptions.findById(id).orElseThrow().getStatut();
    }

    private List<String> titres(Utilisateur u) {
        return notifications.findTop50ByUtilisateurIdOrderByDateCreationDesc(u.getId())
                .stream().map(Notification::getTitre).toList();
    }

    private Integer session(LocalDateTime date, int capacite) {
        return creerExamen(TypeExamen.code, date, capacite, StatutExamen.programme);
    }

    private Integer creerExamen(TypeExamen type, LocalDateTime date, int capacite, StatutExamen statut) {
        Examen e = new Examen();
        e.setTypeExamen(type);
        e.setDateExamen(date);
        e.setLieu("Tunis");
        e.setCapacite(capacite);
        e.setStatut(statut);
        return examens.save(e).getId();
    }

    private Utilisateur creerUtilisateur(Role role) {
        Utilisateur u = new Utilisateur();
        u.setNom(role.name() + " test");
        u.setEmail(role.name() + "-" + UUID.randomUUID() + "@test.tn");
        u.setTelephone("20000000");
        u.setMotDePasse("non-utilise");
        u.setRole(role);
        return utilisateurs.save(u);
    }

    private Utilisateur creerCandidat() {
        Utilisateur u = creerUtilisateur(Role.eleve);
        Eleve e = new Eleve();
        e.setUtilisateur(u);
        eleves.save(e);
        return u;
    }
}
