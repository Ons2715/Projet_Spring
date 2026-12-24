package tn.fst.autoecole1.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.Voiture;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.FormationRepository;
import tn.fst.autoecole1.repository.MoniteurRepository;
import tn.fst.autoecole1.repository.ReclamationRepository;
import tn.fst.autoecole1.repository.UtilisateurRepository;
import tn.fst.autoecole1.security.JwtService;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Routes HTTP : autorisations, codes d'erreur et JSON lu par le frontend (base auto_ecole_test). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/auto_ecole_test?createDatabaseIfNotExist=true",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "autoecole.examen.expiration-intervalle-ms=86400000",
        "spring.mail.username="
})
@AutoConfigureMockMvc
class ControllersIntegrationTest {

    private static final String CARTE =
            "{\"titulaire\":\"Ali Test\",\"numero\":\"4242424242424242\",\"expiration\":\"12/30\",\"cvv\":\"123\"}";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired TransactionTemplate tx;
    @Autowired JwtService jwt;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired EleveRepository eleves;
    @Autowired MoniteurRepository moniteurs;
    @Autowired FormationRepository formations;
    @Autowired ReclamationRepository reclamations;

    private Formation formation;
    private Utilisateur candidat;
    private Utilisateur autre;
    private Utilisateur moniteur;
    private Utilisateur admin;

    /** Chaque test a sa formation : son unique moniteur est donc celui attribué au candidat. */
    @BeforeEach
    void setUp() {
        tx.executeWithoutResult(s -> {
            Formation modele = formations.findAll().get(0);
            formation = new Formation();
            formation.setNom("F-" + UUID.randomUUID());
            formation.setPrix(BigDecimal.TEN);
            formation.setTransmission(modele.getTransmission());
            formation.setTypePratique(modele.getTypePratique());
            formations.save(formation);
            candidat = candidat("Ali Ben Salah");
            autre = candidat("Sami Test");
            moniteur = utilisateur("Moniteur Test", Role.moniteur);
            Moniteur m = new Moniteur();
            m.setUtilisateur(moniteur);
            m.setFormation(formation);
            m.setVoiture(Voiture.KIA_PICANTO);
            moniteurs.save(m);
            admin = utilisateur("Admin Test", Role.admin);
        });
    }

    // ------------------------------------------------------------------ Réservations

    @Test
    void reservation_creationConsultationEtRegles() throws Exception {
        JsonNode creee = lire(appel("POST", "/api/bookings", candidat, reservation("09:00", "2h", CARTE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.date_lecon").exists())
                .andExpect(jsonPath("$.time").value("09:00"))
                .andExpect(jsonPath("$.duree_minutes").value(120))
                .andExpect(jsonPath("$.moniteur_id").value(moniteur.getId()))
                .andExpect(jsonPath("$.prix_seance").value(60.0))
                .andExpect(jsonPath("$.paiement.carte").value("**** 4242")));
        String url = "/api/bookings/" + creee.get("id").asInt();

        appel("GET", "/api/bookings/me", candidat, null).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].statut").value("reservee"));
        appel("GET", "/api/bookings/monitor/me", moniteur, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eleve_nom").value("Ali Ben Salah"));
        appel("GET", "/api/bookings/monitor/me", candidat, null).andExpect(status().isForbidden());
        appel("GET", "/api/bookings", autre, null).andExpect(status().isOk());
        appel("GET", url, candidat, null).andExpect(status().isOk());
        appel("GET", url, autre, null).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value(containsString("consulter")));
        appel("GET", "/api/bookings/999999", candidat, null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
        appel("GET", url + "/voucher", candidat, null).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        appel("GET", url + "/voucher", autre, null).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").exists());

        // Même créneau : le candidat est déjà pris, puis le seul moniteur de la formation l'est aussi.
        appel("POST", "/api/bookings", candidat, reservation("10:00", "1h", CARTE)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("déjà une réservation")));
        appel("POST", "/api/bookings", autre, reservation("10:00", "1h", CARTE)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("Aucun moniteur")));
        appel("PUT", url, candidat, reservation("14:00", "1h", "null")).andExpect(status().isConflict());
        appel("PUT", url, candidat, reservation("14:00", "2h", "null")).andExpect(status().isOk())
                .andExpect(jsonPath("$.time").value("14:00"));
    }

    @Test
    void reservation_requetesInvalides() throws Exception {
        appel("POST", "/api/bookings", candidat, "{}").andExpect(status().isBadRequest());
        appel("POST", "/api/bookings", candidat, reservation("09:00", "abc", CARTE)).andExpect(status().isBadRequest());
        appel("POST", "/api/bookings", candidat, reservation("09:00", "1h", "null"))
                .andExpect(status().isPaymentRequired());
        appel("POST", "/api/bookings", moniteur, reservation("09:00", "1h", CARTE)).andExpect(status().isForbidden());
        appel("POST", "/api/bookings", null, reservation("09:00", "1h", CARTE)).andExpect(status().isUnauthorized());
        appel("GET", "/api/bookings/me", candidat, null).andExpect(jsonPath("$", hasSize(0)));
        appel("GET", "/api/bookings/tarif?duration=2h", candidat, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.duree_minutes").value(120))
                .andExpect(jsonPath("$.montant").value(60.0));
        appel("GET", "/api/bookings/tarif?duration=0", candidat, null).andExpect(status().isBadRequest());
        appel("GET", "/api/bookings/abc", candidat, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    // ------------------------------------------------------------------ Profil, élèves, moniteurs

    @Test
    void profil_lectureEtModification() throws Exception {
        appel("GET", "/api/users/me", candidat, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ali"))
                .andExpect(jsonPath("$.formation_nom").value(formation.getNom()))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("motDePasse"))));
        appel("PATCH", "/api/users/me", candidat, "{\"lastName\":\"Trabelsi\",\"telephone\":\"22222222\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Ali Trabelsi"))
                .andExpect(jsonPath("$.telephone").value("22222222"));
        appel("PATCH", "/api/users/me", candidat, "{\"email\":\"" + autre.getEmail() + "\"}")
                .andExpect(status().isConflict());
        appel("PATCH", "/api/users/me", candidat, "{\"firstName\":\"Nouveau\",\"telephone\":\" \"}")
                .andExpect(status().isBadRequest());
        appel("GET", "/api/users/me", candidat, null).andExpect(jsonPath("$.nom").value("Ali Trabelsi"));
        appel("PATCH", "/api/users/me/photo", candidat, "{\"photo\":\"data:image/png;base64,AA\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.photo").value("data:image/png;base64,AA"));
        appel("PATCH", "/api/users/me/photo", candidat, "{}").andExpect(status().isBadRequest());
        appel("POST", "/api/users/me/password", candidat, "{\"code\":\"000000\",\"newPassword\":\"nouveau-mdp\"}")
                .andExpect(status().is4xxClientError()).andExpect(jsonPath("$.error").exists());
    }

    @Test
    void elevesEtMoniteurs() throws Exception {
        appel("GET", "/api/monitors/me/assigned", candidat, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.assigned").value(true))
                .andExpect(jsonPath("$.nom").value("Moniteur Test"));
        appel("GET", "/api/students/monitor/me", moniteur, null).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].heures_conduite_effectuees").value(0));
        appel("GET", "/api/students/monitor/me", candidat, null).andExpect(status().isForbidden());

        String choix = "{\"formationId\":" + formations.findAll().get(1).getId() + "}";
        String url = "/api/students/" + candidat.getId() + "/formation";
        appel("PUT", url, autre, choix).andExpect(status().isForbidden());
        appel("PUT", url, candidat, "{}").andExpect(status().isBadRequest());
        appel("PUT", url, candidat, choix).andExpect(status().isOk())
                .andExpect(jsonPath("$.eleveId").value(candidat.getId()));
        appel("GET", "/api/students/monitor/me", moniteur, null).andExpect(jsonPath("$", hasSize(1)));
    }

    // ------------------------------------------------------------------ Réclamations

    @Test
    void reclamations() throws Exception {
        JsonNode r = lire(appel("POST", "/api/reclamations", candidat,
                "{\"raison\":\" Retard \",\"personneConcerneeId\":" + moniteur.getId() + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.raison").value("Retard"))
                .andExpect(jsonPath("$.personne_concernee_role").value("moniteur")));
        appel("POST", "/api/reclamations", candidat, "{\"raison\":\"x\",\"personneConcerneeId\":" + autre.getId() + "}")
                .andExpect(status().isBadRequest());
        appel("POST", "/api/reclamations", candidat, "{\"raison\":\"x\",\"reservationRef\":\"faux\"}")
                .andExpect(status().isBadRequest());
        appel("GET", "/api/reclamations", candidat, null).andExpect(status().isForbidden());
        appel("GET", "/api/reclamations", admin, null).andExpect(status().isOk());
        String url = "/api/reclamations/" + r.get("id").asInt() + "/traiter";
        appel("PATCH", url, candidat, "{}").andExpect(status().isForbidden());
        appel("PATCH", url, admin, "{}").andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("traitee"));
        appel("PATCH", "/api/reclamations/999999/traiter", admin, "{}").andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ Administration

    @Test
    void administration() throws Exception {
        String compte = "{\"role\":\"eleve\",\"nom\":\"Nouveau Compte\",\"email\":\"" + UUID.randomUUID()
                + "@test.tn\",\"telephone\":\"22222222\",\"password\":\"motdepasse\",\"formationId\":" + formation.getId() + "}";
        appel("POST", "/api/admin/users", candidat, compte).andExpect(status().isForbidden());
        JsonNode cree = lire(appel("POST", "/api/admin/users", admin, compte).andExpect(status().isCreated())
                .andExpect(jsonPath("$.formation_nom").value(formation.getNom())));
        String url = "/api/admin/users/" + cree.get("id").asInt();
        appel("PUT", url, admin, "{\"nom\":\"Nom Modifié\"}").andExpect(jsonPath("$.nom").value("Nom Modifié"));
        appel("PATCH", url + "/statut", admin, "{\"actif\":false}").andExpect(jsonPath("$.actif").value(false));
        appel("PATCH", url + "/password", admin, "{\"password\":\"court\"}").andExpect(status().isBadRequest());
        appel("GET", url + "/historique", admin, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.formation_nom").value(formation.getNom()))
                .andExpect(jsonPath("$.resume_seances.total").value(0))
                .andExpect(jsonPath("$.examens").isArray());
        appel("GET", "/api/admin/candidats?page=0&size=2", admin, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber());
        appel("DELETE", url, admin, null).andExpect(status().isOk()).andExpect(jsonPath("$.message").exists());
        appel("DELETE", "/api/admin/users/" + admin.getId(), admin, null).andExpect(status().isBadRequest());

        // Un compte lié à une réclamation ne peut pas être supprimé.
        appel("POST", "/api/reclamations", candidat, "{\"raison\":\"x\",\"personneConcerneeId\":" + moniteur.getId() + "}");
        appel("DELETE", "/api/admin/users/" + candidat.getId(), admin, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("désactivez-le")));

        JsonNode tableau = lire(appel("GET", "/api/admin/dashboard", admin, null).andExpect(status().isOk()));
        assertThat(tableau.fieldNames()).toIterable().containsExactlyInAnyOrder(
                "du", "au", "kpis", "comptes", "par_statut", "serie", "reservations", "annulations");
        assertThat(tableau.get("kpis").fieldNames()).toIterable().containsExactlyInAnyOrder(
                "reservations", "a_venir", "terminees", "annulations", "absences", "annulations_candidat",
                "annulations_moniteur", "taux_annulation", "montant_encaisse", "montant_rembourse",
                "indemnites_moniteurs", "revenu_net");
        assertThat(tableau.get("serie")).hasSize(30);
        appel("GET", "/api/admin/dashboard?du=2030-01-02&au=2030-01-01", admin, null).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ CRUD

    @Test
    void crud_reserveALAdministrateur() throws Exception {
        for (String route : List.of("documents", "options", "payments", "questions", "quizzes", "quiz-results",
                "sessions", "payment-installments")) {
            appel("GET", "/api/" + route, candidat, null).andExpect(status().isForbidden());
            appel("DELETE", "/api/" + route + "/1", candidat, null).andExpect(status().isForbidden());
            appel("GET", "/api/" + route, admin, null).andExpect(status().isOk());
            appel("GET", "/api/" + route + "/999999", admin, null).andExpect(status().isNotFound());
            // Corps vide : champs obligatoires absents.
            appel("POST", "/api/" + route, admin, "{}").andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").exists());
        }
        // Les comptes ne se créent et ne se modifient que par /api/admin/users.
        for (String route : List.of("users", "students", "monitors")) {
            appel("POST", "/api/" + route, candidat, "{\"role\":\"admin\"}").andExpect(status().is4xxClientError());
            appel("PUT", "/api/" + route + "/" + candidat.getId(), candidat, "{\"role\":\"admin\"}")
                    .andExpect(status().is4xxClientError());
        }
    }

    @Test
    void crud_cycleComplet() throws Exception {
        int quiz = creer("quizzes", "{\"titre\":\"Code\",\"description\":\"d\"}");
        int question = creer("questions", "{\"quizId\":" + quiz + ",\"question\":\"Q ?\",\"reponseCorrecte\":\"A\"}");
        creer("options", "{\"questionId\":" + question + ",\"texte\":\"A\",\"estCorrecte\":true}");
        creer("quiz-results", "{\"eleveId\":" + candidat.getId() + ",\"quizId\":" + quiz + ",\"score\":80}");
        creer("documents", "{\"utilisateurId\":" + candidat.getId()
                + ",\"type\":\"cin\",\"nomFichier\":\"cin.pdf\",\"fichierChemin\":\"x.pdf\"}");
        int tranche = creer("payment-installments",
                "{\"eleveId\":" + candidat.getId() + ",\"numeroTranche\":1,\"montantPrevu\":100}");
        creer("payments", "{\"trancheId\":" + tranche + ",\"eleveId\":" + candidat.getId() + ",\"montant\":50}");
        int seance = creer("sessions", "{\"eleveId\":" + candidat.getId() + ",\"moniteurId\":" + moniteur.getId()
                + ",\"dateLecon\":\"2030-01-01T10:00:00\"}");

        appel("GET", "/api/quizzes/" + quiz, admin, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options[0].estCorrecte").value(true));
        appel("PUT", "/api/quizzes/" + quiz, admin, "{\"titre\":\"Code 2\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("Code 2"));
        appel("POST", "/api/questions", admin, "{\"quizId\":999999,\"question\":\"Q\",\"reponseCorrecte\":\"A\"}")
                .andExpect(status().isBadRequest());
        appel("DELETE", "/api/quizzes/" + quiz, admin, null).andExpect(status().isConflict());
        appel("DELETE", "/api/sessions/" + seance, admin, null).andExpect(status().isNoContent());
        appel("GET", "/api/sessions/" + seance, admin, null).andExpect(status().isNotFound());
    }

    /** Requête -> entité : un champ facultatif absent garde sa valeur, un champ vidé est effacé. */
    @Test
    void crud_modificationPartielle() throws Exception {
        String seance = "{\"eleveId\":" + candidat.getId() + ",\"moniteurId\":" + moniteur.getId()
                + ",\"dateLecon\":\"2030-01-01T10:00:00\"";
        String url = "/api/sessions/" + creer("sessions",
                seance + ",\"dureeMinutes\":90,\"statut\":\"annulee\",\"adresseDepart\":\"Tunis\"}");
        appel("PUT", url, admin, seance + "}").andExpect(status().isOk())
                .andExpect(jsonPath("$.dureeMinutes").value(90))
                .andExpect(jsonPath("$.statut").value("annulee"))
                .andExpect(jsonPath("$.adresseDepart").isEmpty())
                .andExpect(jsonPath("$.moniteurId").value(moniteur.getId()));
        appel("PUT", url, admin, seance.replace("\"moniteurId\":" + moniteur.getId(), "\"moniteurId\":999999") + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Moniteur introuvable."));

        String paiement = "/api/payments/" + creer("payments",
                "{\"eleveId\":" + candidat.getId() + ",\"montant\":50,\"methode\":\"carte\",\"reference\":\"R1\"}");
        appel("PUT", paiement, admin, "{\"montant\":60}").andExpect(status().isOk())
                .andExpect(jsonPath("$.montant").value(60))
                .andExpect(jsonPath("$.methode").value("carte"))
                .andExpect(jsonPath("$.eleveId").isEmpty())
                .andExpect(jsonPath("$.reference").isEmpty());
    }

    @Test
    void inscription_creeUnCandidat() throws Exception {
        String email = UUID.randomUUID() + "@test.tn";
        String corps = "{\"firstName\":\"Lina\",\"lastName\":\"Test\",\"email\":\"" + email
                + "\",\"telephone\":\"22222222\",\"password\":\"motdepasse\",\"photo\":\"data:image/png;base64,AA\","
                + "\"role\":\"admin\",\"formationId\":";
        appel("POST", "/api/auth/register", null, corps + "999999}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Formation introuvable."));
        assertThat(utilisateurs.existsByEmail(email)).isFalse();
        appel("POST", "/api/auth/register", null, corps + formation.getId() + "}")
                .andExpect(status().is2xxSuccessful()).andExpect(jsonPath("$.token").exists());

        Utilisateur cree = utilisateurs.findByEmail(email).orElseThrow();
        assertThat(cree.getNom()).isEqualTo("Lina Test");
        assertThat(cree.getRole()).isEqualTo(Role.eleve);
        assertThat(cree.getAdresse()).isEmpty();
        assertThat(cree.isActif()).isTrue();
        assertThat(cree.getPhotoProfil()).isEqualTo("data:image/png;base64,AA");
        appel("GET", "/api/users/me", cree, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.formation_nom").value(formation.getNom()));
        appel("POST", "/api/auth/login", null, "{\"email\":\"" + email + "\",\"password\":\"motdepasse\"}")
                .andExpect(status().isOk());
    }

    /** Compte moniteur : la modification ne touche que les champs envoyés. */
    @Test
    void administration_compteMoniteur() throws Exception {
        String corps = "{\"role\":\"moniteur\",\"nom\":\"Moni Teur\",\"email\":\"" + UUID.randomUUID()
                + "@test.tn\",\"telephone\":\"22222222\",\"adresse\":\" Tunis \",\"password\":\"motdepasse\","
                + "\"photo\":\"data:image/png;base64,AA\",\"voiture\":\"Kia Picanto\",\"formationId\":" + formation.getId() + "}";
        Integer id = lire(appel("POST", "/api/admin/users", admin, corps).andExpect(status().isCreated())
                .andExpect(jsonPath("$.voiture").value("Kia Picanto"))).get("id").asInt();
        String url = "/api/admin/users/" + id;
        appel("PUT", url, admin, "{\"voiture\":\"Peugeot 208\",\"photo\":\"\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.voiture").value("Peugeot 208"))
                .andExpect(jsonPath("$.nom").value("Moni Teur"))
                .andExpect(jsonPath("$.formation_nom").value(formation.getNom()));
        Utilisateur cree = utilisateurs.findById(id).orElseThrow();
        assertThat(cree.getAdresse()).isEqualTo("Tunis");
        assertThat(cree.getTelephone()).isEqualTo("22222222");
        assertThat(cree.getPhotoProfil()).isEqualTo("data:image/png;base64,AA");
        assertThat(cree.getRole()).isEqualTo(Role.moniteur);
    }

    @Test
    void reclamation_avecPieceJointe() throws Exception {
        int id = lire(appel("POST", "/api/reclamations", moniteur, "{\"raison\":\"x\",\"personneConcerneeId\":" + candidat.getId()
                + ",\"pieceNom\":\"a.txt\",\"pieceType\":\"text/plain\",\"pieceData\":\"data:text/plain;base64,QUJD\"}")
                .andExpect(status().isCreated())
                .andExpect(content().string(containsString("a.txt")))
                .andExpect(content().string(containsString("data:text/plain;base64,QUJD")))).get("id").asInt();
        // Fichier créé par ce test.
        Files.delete(Path.of("uploads", reclamations.findById(id).orElseThrow().getPieceChemin()));
    }

    @Test
    void formations_lecturePubliqueEcritureAdmin() throws Exception {
        appel("GET", "/api/formations", null, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].typePratique").exists())
                .andExpect(jsonPath("$[0].transmission").exists())
                .andExpect(jsonPath("$[0].heuresTotales").exists());
        appel("GET", "/api/formations/page?size=2&sortBy=nom", null, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
        appel("GET", "/api/formations/page?sortBy=inconnu", null, null).andExpect(status().isBadRequest());
        String corps = "{\"nom\":\"" + UUID.randomUUID()
                + "\",\"prix\":500,\"transmission\":\"MANUELLE\",\"typePratique\":\"RECYCLAGE\"}";
        appel("POST", "/api/formations", candidat, corps).andExpect(status().isForbidden());
        int id = creer("formations", corps);
        appel("POST", "/api/formations", admin, corps).andExpect(status().isConflict());
        appel("PUT", "/api/formations/" + id, admin, corps.replace("500", "600")).andExpect(status().isOk())
                .andExpect(jsonPath("$.prix").value(600));
        appel("DELETE", "/api/formations/" + id, admin, null).andExpect(status().isNoContent());
        appel("DELETE", "/api/formations/" + formation.getId(), admin, null).andExpect(status().isConflict());
    }

    @Test
    void notificationsPolitiqueEtAuthentification() throws Exception {
        appel("GET", "/api/notifications/me", candidat, null).andExpect(status().isOk());
        appel("PATCH", "/api/notifications/999999/lue", candidat, "{}").andExpect(status().isNotFound());
        appel("GET", "/api/annulations/politique", candidat, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.passerelleSimulee").value(true));
        appel("GET", "/api/auth/email-disponible?email=" + candidat.getEmail(), null, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.disponible").value(false));
        appel("GET", "/api/auth/email-disponible", null, null).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ Outils

    private int creer(String route, String corps) throws Exception {
        return lire(appel("POST", "/api/" + route, admin, corps).andExpect(status().isCreated())).get("id").asInt();
    }

    private ResultActions appel(String methode, String url, Utilisateur u, String corps) throws Exception {
        MockHttpServletRequestBuilder requete = request(HttpMethod.valueOf(methode), url);
        if (u != null) requete.header("Authorization", "Bearer " + jwt.genererJeton(u));
        if (corps != null) requete.contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(requete);
    }

    private JsonNode lire(ResultActions resultat) throws Exception {
        return json.readTree(resultat.andReturn().getResponse().getContentAsByteArray());
    }

    private static String reservation(String heure, String duree, String carte) {
        return "{\"date\":\"" + LocalDate.now().plusDays(10) + "\",\"time\":\"" + heure + "\",\"duration\":\"" + duree
                + "\",\"place\":\"Tunis\",\"paiement\":" + carte + "}";
    }

    private Utilisateur utilisateur(String nom, Role role) {
        Utilisateur u = new Utilisateur();
        u.setNom(nom);
        u.setEmail(UUID.randomUUID() + "@test.tn");
        u.setTelephone("20000000");
        u.setMotDePasse("inutilisé");
        u.setRole(role);
        return utilisateurs.save(u);
    }

    private Utilisateur candidat(String nom) {
        Utilisateur u = utilisateur(nom, Role.eleve);
        Eleve e = new Eleve();
        e.setUtilisateur(u);
        e.setFormation(formation);
        eleves.save(e);
        return u;
    }
}
