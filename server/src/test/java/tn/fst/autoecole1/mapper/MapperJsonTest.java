package tn.fst.autoecole1.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.AnnulePar;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.TypeAnnulation;
import tn.fst.autoecole1.Entity.Enum.Voiture;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie que les mappers MapStruct produisent les noms de champs JSON attendus par le frontend. */
class MapperJsonTest {

    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private final AdminMapper adminMapper = Mappers.getMapper(AdminMapper.class);
    private final AuthMapper authMapper = Mappers.getMapper(AuthMapper.class);

    private final Formation formation = formation();
    private final Utilisateur candidat = utilisateur(1, "Ali", Role.eleve);
    private final Utilisateur encadrant = utilisateur(2, "Sami", Role.moniteur);
    private final Eleve eleve = eleve();
    private final Moniteur moniteur = moniteur();

    @Test
    void reponseAuthentification() {
        JsonNode n = json.valueToTree(authMapper.toAuthResponse(candidat, "jeton"));
        assertThat(n.get("token").asText()).isEqualTo("jeton");
        assertThat(n.get("user").get("name").asText()).isEqualTo("Ali");
        assertThat(n.get("user").get("firstName").asText()).isEqualTo("Ali");
        assertThat(n.get("user").get("role").asText()).isEqualTo("eleve");
        assertThat(n.toString()).doesNotContain("motDePasse", "hash-secret");
    }

    @Test
    void compteCandidatEnSnakeCase() {
        JsonNode n = json.valueToTree(adminMapper.toCompte(candidat, eleve, null, List.of(moniteur), 3,
                adminMapper.resumeSeances(List.of()), adminMapper.resumeExamens(List.of())));
        assertThat(n.get("nb_reservations").asLong()).isEqualTo(3);
        assertThat(n.get("id_formation").asInt()).isEqualTo(7);
        assertThat(n.get("formation_nom").asText()).isEqualTo("Permis B");
        assertThat(n.get("heures_totales").asInt()).isEqualTo(20);
        assertThat(n.get("encadre_par").asText()).isEqualTo("Sami");
        assertThat(n.get("resume_seances").has("a_venir")).isTrue();
        assertThat(n.get("resume_examens").has("en_cours")).isTrue();
        assertThat(n.has("voiture")).isFalse();
        assertThat(n.toString()).doesNotContain("hash-secret");
    }

    @Test
    void compteMoniteurAvecLibelleDeVoiture() {
        JsonNode n = json.valueToTree(adminMapper.toCompte(encadrant, null, moniteur, List.of(moniteur), 0, null, null));
        assertThat(n.get("id").asInt()).isEqualTo(2);
        assertThat(n.get("voiture").asText()).isEqualTo("Kia Picanto");
        assertThat(n.get("formation_nom").asText()).isEqualTo("Permis B");
        assertThat(n.has("encadre_par")).isFalse();
        assertThat(n.has("resume_seances")).isFalse();
    }

    @Test
    void seanceHistoriqueAvecEtSansAnnulation() {
        Reservation r = new Reservation();
        r.setId(10);
        r.setEleve(eleve);
        r.setMoniteur(moniteur);
        r.setDateReservation(LocalDateTime.of(2027, 1, 10, 9, 0));
        JsonNode sans = json.valueToTree(adminMapper.toSeanceHistorique(r, null));
        assertThat(sans.has("annulation_par")).isFalse();
        // Sans date de création, on se rabat sur la date de la séance.
        assertThat(sans.get("date_creation")).isEqualTo(sans.get("date_seance"));

        Annulation a = new Annulation();
        a.setId(99);
        a.setReservation(r);
        a.setAnnulePar(AnnulePar.MONITEUR);
        JsonNode avec = json.valueToTree(adminMapper.toSeanceHistorique(r, a));
        assertThat(avec.get("id").asInt()).isEqualTo(10);
        assertThat(avec.get("annulation_par").asText()).isEqualTo("MONITEUR");
        a.setType(TypeAnnulation.ABSENCE);
        avec = json.valueToTree(adminMapper.toSeanceHistorique(r, a));
        assertThat(avec.get("annulation_par").asText()).isEqualTo("ABSENCE");
    }

    private static Formation formation() {
        Formation f = new Formation();
        f.setId(7);
        f.setNom("Permis B");
        return f;
    }

    private static Utilisateur utilisateur(int id, String nom, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setNom(nom);
        u.setEmail(nom.toLowerCase() + "@exemple.tn");
        u.setMotDePasse("hash-secret");
        u.setTelephone("20000000");
        u.setRole(role);
        return u;
    }

    private Eleve eleve() {
        Eleve e = new Eleve();
        e.setId(1);
        e.setUtilisateur(candidat);
        e.setFormation(formation);
        return e;
    }

    private Moniteur moniteur() {
        Moniteur m = new Moniteur();
        m.setId(2);
        m.setUtilisateur(encadrant);
        m.setFormation(formation);
        m.setVoiture(Voiture.KIA_PICANTO);
        return m;
    }
}
