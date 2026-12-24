package tn.fst.autoecole1.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Utilisateur;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Vérifie le JSON de /api/monitors/me/assigned attendu par le frontend. */
class MoniteurMapperTest {

    private final MoniteurMapper mapper = Mappers.getMapper(MoniteurMapper.class);
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void moniteurAffecte() throws Exception {
        Utilisateur u = new Utilisateur();
        u.setNom(" Ali Ben Salah ");
        u.setEmail("ali@test.tn");
        Moniteur m = new Moniteur();
        m.setId(7);
        m.setUtilisateur(u);
        Formation f = new Formation();
        f.setId(2);
        f.setNom("Permis B");

        // Les champs null du profil restent présents, "message" est absent.
        assertEquals(json.readTree("""
                {"assigned":true,"id":7,"nom":"Ali Ben Salah","firstName":"","lastName":"Ali Ben Salah",
                 "telephone":null,"phone":null,"email":"ali@test.tn","photo":null,
                 "formation_nom":"Permis B","formation_id":2}"""),
                json.readTree(json.writeValueAsString(mapper.toAssigne(m, f))));
    }

    @Test
    void aucunMoniteur() throws Exception {
        assertEquals(json.readTree("""
                {"assigned":false,"nom":"","firstName":"","lastName":"","telephone":"","phone":"",
                 "email":"","photo":"","formation_nom":"",
                 "message":"Aucune formation choisie par cet eleve"}"""),
                json.readTree(json.writeValueAsString(mapper.aucun(""))));
    }
}
