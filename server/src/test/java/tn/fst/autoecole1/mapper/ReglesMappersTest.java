package tn.fst.autoecole1.mapper;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.MethodePaiement;
import tn.fst.autoecole1.Entity.Enum.StatutPaiement;
import tn.fst.autoecole1.Entity.Enum.StatutSeance;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Question;
import tn.fst.autoecole1.Entity.Quiz;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Seance;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.auth.RegisterRequest;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementRequest;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionRequest;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceRequest;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Les mappers ne lisent pas la base, reçoivent les entités liées et acceptent les valeurs absentes. */
class ReglesMappersTest {

    @Test
    void aucunRepositoryDansLesMappers() throws IOException {
        List<Path> fichiers;
        try (Stream<Path> s = Files.list(Path.of("src/main/java/tn/fst/autoecole1/mapper"))) {
            fichiers = s.toList();
        }
        assertThat(fichiers).isNotEmpty();
        for (Path fichier : fichiers) {
            assertThat(Files.readString(fichier)).as(fichier.toString())
                    .doesNotContain("Repository;", "JpaRepository", "@Autowired", "EntityManager", "findById");
        }
    }

    @Test
    void seance_recoitSesEntitesLiees() {
        SeanceMapper mapper = Mappers.getMapper(SeanceMapper.class);
        Eleve eleve = new Eleve();
        eleve.setId(1);
        Moniteur moniteur = new Moniteur();
        moniteur.setId(2);
        Seance seance = new Seance();
        seance.setId(9);
        seance.setDureeMinutes(90);
        seance.setStatut(StatutSeance.annulee);
        seance.setAdresseDepart("Tunis");

        mapper.appliquer(new SeanceRequest(1, 2, LocalDateTime.of(2030, 1, 1, 10, 0), null, null, null, null),
                eleve, moniteur, seance);

        assertThat(seance.getId()).isEqualTo(9);
        assertThat(seance.getEleve()).isSameAs(eleve);
        assertThat(seance.getMoniteur()).isSameAs(moniteur);
        assertThat(seance.getDureeMinutes()).isEqualTo(90);
        assertThat(seance.getStatut()).isEqualTo(StatutSeance.annulee);
        assertThat(seance.getAdresseDepart()).isNull();
    }

    @Test
    void paiement_nePrendRienDansLesEntitesLiees() {
        PaiementMapper mapper = Mappers.getMapper(PaiementMapper.class);
        Eleve eleve = new Eleve();
        eleve.setId(1);
        Reservation reservation = new Reservation();
        reservation.setId(5);
        Paiement paiement = new Paiement();
        paiement.setMethode(MethodePaiement.carte);

        PaiementRequest request = new PaiementRequest(null, 1, 5, null, null, BigDecimal.TEN, null, null, "R1");
        mapper.appliquer(request, null, eleve, reservation, paiement);
        assertThat(paiement.getId()).isNull();
        assertThat(paiement.getTranche()).isNull();
        assertThat(paiement.getReservation()).isSameAs(reservation);
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.en_attente);
        assertThat(paiement.getMethode()).isEqualTo(MethodePaiement.carte);

        // Sans entité liée, le lien est effacé.
        mapper.appliquer(request, null, null, null, paiement);
        assertThat(paiement.getEleve()).isNull();
        assertThat(paiement.getReservation()).isNull();
    }

    @Test
    void question_garderSonIdEtSesOptions() {
        Quiz quiz = new Quiz();
        quiz.setId(3);
        Question question = new Question();
        question.setId(7);
        Mappers.getMapper(QuizMapper.class).appliquer(new QuestionRequest(3, "Q ?", "A"), quiz, question);
        assertThat(question.getId()).isEqualTo(7);
        assertThat(question.getQuiz()).isSameAs(quiz);
        assertThat(question.getQuestion()).isEqualTo("Q ?");
        assertThat(question.getOptions()).isEmpty();
    }

    @Test
    void valeursAbsentes_sansNullPointerException() {
        Utilisateur sansNom = new Utilisateur();
        var profil = Mappers.getMapper(UtilisateurMapper.class).toProfil(sansNom, null, null);
        assertThat(profil.firstName()).isEmpty();
        assertThat(profil.lastName()).isEmpty();
        assertThat(Mappers.getMapper(MoniteurMapper.class).aucun(null).assigned()).isFalse();
        assertThat(AdminMapper.annulationPar(null)).isNull();
        assertThat(AdminMapper.annulationPar(new Annulation())).isNull();

        RegisterRequest inscription = new RegisterRequest();
        inscription.firstName = "Lina";
        assertThat(AuthMapper.nomComplet(inscription)).isEqualTo("Lina");
        inscription.lastName = "Test";
        assertThat(AuthMapper.nomComplet(inscription)).isEqualTo("Lina Test");
    }
}
