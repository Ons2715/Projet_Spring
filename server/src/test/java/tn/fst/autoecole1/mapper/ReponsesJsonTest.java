package tn.fst.autoecole1.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.projection.SpelAwareProxyProjectionFactory;
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.*;
import tn.fst.autoecole1.repository.EleveRepository.MonitorStudentView;
import tn.fst.autoecole1.repository.ReservationRepository.BookingSlotView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Vérifie les noms et la présence des champs JSON attendus par le frontend. */
class ReponsesJsonTest {

    private final ReservationMapper reservations = Mappers.getMapper(ReservationMapper.class);
    private final ReclamationMapper reclamations = Mappers.getMapper(ReclamationMapper.class);
    private final UtilisateurMapper utilisateurs = Mappers.getMapper(UtilisateurMapper.class);
    private final MoniteurMapper moniteurs = Mappers.getMapper(MoniteurMapper.class);

    private static final String RESERVATION = """
            "id":5,"date_lecon":"2030-01-02T09:00:00","date":"2030-01-02","time":"09:00","duree_minutes":60,
            "statut":"reservee","adresse_depart":"Tunis","note":null,"prix_seance":40,"date_validation":null,
            "mode_validation":null,"moniteur_id":7,"moniteur_nom":"Ali Ben Salah","moniteur_telephone":"22"
            """;

    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final Formation formation = new Formation();
    private final Moniteur moniteur = new Moniteur();
    private final Eleve eleve = new Eleve();
    private final Reservation reservation = new Reservation();

    @BeforeEach
    void setUp() {
        formation.setId(2);
        formation.setNom("Permis B");
        moniteur.setId(7);
        moniteur.setUtilisateur(utilisateur(7, "Ali Ben Salah", "22", Role.moniteur));
        moniteur.setFormation(formation);
        moniteur.setVoiture(Voiture.values()[0]);
        eleve.setId(9);
        eleve.setUtilisateur(utilisateur(9, "Sami", "33", Role.eleve));
        eleve.setFormation(formation);
        reservation.setId(5);
        reservation.setEleve(eleve);
        reservation.setMoniteur(moniteur);
        reservation.setDateReservation(LocalDateTime.of(2030, 1, 2, 9, 0));
        reservation.setAdresseDepart("Tunis");
        reservation.setPrixSeance(new BigDecimal("40"));
    }

    @Test
    void reservations() throws Exception {
        verifier("{" + RESERVATION + "}", reservations.toDto(reservation));
        verifier("{" + RESERVATION + ",\"date_annulation\":null}",
                reservations.toCandidat(reservation, null));
        verifier("{" + RESERVATION + """
                ,"eleve_id":9,"eleve_nom":"Sami","eleve_email":"9@test.tn","eleve_telephone":"33",
                "formation_nom":"Permis B"}""", reservations.toMoniteur(reservation));
    }

    @Test
    void reservationCreee() throws Exception {
        Paiement p = new Paiement();
        p.setMontant(new BigDecimal("40"));
        p.setReference("REF");
        verifier("{" + RESERVATION + """
                ,"paiement":{"montant":40,"statut":"en_attente","reference":"REF","carte":"**** 4242",
                "simule":false}}""",
                reservations.toCreee(reservation, reservations.toRecu(p, "4242")));
        verifier("{" + RESERVATION + "}", reservations.toCreee(reservation, null));
    }

    @Test
    void creneau() throws Exception {
        BookingSlotView vue = new SpelAwareProxyProjectionFactory().createProjection(BookingSlotView.class,
                Map.of("id", 5, "dateReservation", reservation.getDateReservation(), "dureeMinutes", 60,
                        "statut", StatutReservation.reservee, "moniteurId", 7, "eleveId", 9));
        verifier("""
                {"id":5,"date_lecon":"2030-01-02T09:00:00","date":"2030-01-02","time":"09:00",
                 "duree_minutes":60,"statut":"reservee","moniteur_id":7,"eleve_id":9}""", reservations.toCreneau(vue));
    }

    @Test
    void reclamation() throws Exception {
        Reclamation r = new Reclamation();
        r.setId(1);
        r.setRaison("Retard");
        r.setUtilisateur(eleve.getUtilisateur());
        r.setPersonneConcernee(moniteur.getUtilisateur());
        String base = """
                {"id":1,"raison":"Retard","statut":"nouvelle","date_creation":null,"piece_nom":null,
                 "utilisateur_id":9,"utilisateur_nom":"Sami","utilisateur_email":"9@test.tn",
                 "utilisateur_telephone":"33","utilisateur_role":"eleve","personne_concernee_id":7,
                 "personne_concernee_nom":"Ali Ben Salah","personne_concernee_email":"7@test.tn",
                 "personne_concernee_telephone":"22","personne_concernee_role":"moniteur",
                 "reservation_id":""";
        verifier(base + "null}", reclamations.toDto(r, chemin -> new byte[0]));

        r.setReservation(reservation);
        r.setPieceChemin("f");
        r.setPieceType("image/png");
        verifier(base + """
                5,"moniteur_nom":"Ali Ben Salah","moniteur_telephone":"22",
                "piece_data":"data:image/png;base64,YWJj"}""", reclamations.toDto(r, chemin -> "abc".getBytes()));
        r.setPieceType("<script>");
        assertEquals("data:application/octet-stream;base64,YWJj",
                reclamations.toDto(r, chemin -> "abc".getBytes()).pieceData());
    }

    @Test
    void profils() throws Exception {
        verifier("""
                {"id":7,"nom":"Ali Ben Salah","name":"Ali Ben Salah","firstName":"Ali","lastName":"Ben Salah",
                 "email":"7@test.tn","telephone":"22","phone":"22","adresse":"","address":"","photo":null,
                 "role":"moniteur","formation_nom":"Permis B","id_formation":2,"voiture":"%s"}"""
                .formatted(moniteur.getVoiture().getLibelle()),
                utilisateurs.toProfil(moniteur.getUtilisateur(), null, moniteur));
        verifier("""
                {"id":9,"nom":"Sami","name":"Sami","firstName":"Sami","lastName":"","email":"9@test.tn",
                 "telephone":"33","phone":"33","adresse":"","address":"","photo":null,"role":"eleve",
                 "heures_effectuees":0,"formation_nom":"Permis B","heures_totales":20}""",
                utilisateurs.toProfil(eleve.getUtilisateur(), eleve, null));
    }

    @Test
    void candidat() throws Exception {
        MonitorStudentView vue = new SpelAwareProxyProjectionFactory().createProjection(MonitorStudentView.class,
                Map.of("id", 9, "nom", "Sami", "email", "9@test.tn", "telephone", "33", "photo", "p",
                        "formationNom", "Permis B", "heuresEffectuees", BigDecimal.ONE, "heuresTotales", 20,
                        "dateInscription", LocalDate.of(2030, 1, 1)));
        verifier("""
                {"id":9,"nom":"Sami","email":"9@test.tn","telephone":"33","photo":"p",
                 "formation_nom":"Permis B","heures_effectuees":1,"heures_conduite_effectuees":3,
                 "heures_totales":20,"date_inscription":"2030-01-01"}""", moniteurs.toCandidat(vue, 3));
    }

    private void verifier(String attendu, Object dto) throws Exception {
        assertEquals(json.readTree(attendu), json.readTree(json.writeValueAsString(dto)));
    }

    private static Utilisateur utilisateur(int id, String nom, String telephone, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setNom(nom);
        u.setEmail(id + "@test.tn");
        u.setTelephone(telephone);
        u.setRole(role);
        return u;
    }
}
