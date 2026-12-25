package tn.fst.autoecole1.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Question;
import tn.fst.autoecole1.Entity.Quiz;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.TranchePaiement;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.MoniteurRepository;
import tn.fst.autoecole1.repository.QuestionRepository;
import tn.fst.autoecole1.repository.QuizRepository;
import tn.fst.autoecole1.repository.ReservationRepository;
import tn.fst.autoecole1.repository.TranchePaiementRepository;
import tn.fst.autoecole1.repository.UtilisateurRepository;

/**
 * Utilisé par les services pour passer d'un id reçu dans une requête à l'entité liée
 * (eleveId -> Eleve), avant d'appeler un mapper. Un id absent donne null ; un id inconnu donne une erreur 400.
 */
@Service
@RequiredArgsConstructor
public class LiensEntites {

    private final UtilisateurRepository utilisateurs;
    private final EleveRepository eleves;
    private final MoniteurRepository moniteurs;
    private final ReservationRepository reservations;
    private final TranchePaiementRepository tranches;
    private final QuizRepository quiz;
    private final QuestionRepository questions;

    /** Utilisateur lié à cet id. */
    public Utilisateur utilisateur(Integer id) { return trouver(utilisateurs, id, "Utilisateur"); }

    /** Élève lié à cet id. */
    public Eleve eleve(Integer id) { return trouver(eleves, id, "Élève"); }

    /** Moniteur lié à cet id. */
    public Moniteur moniteur(Integer id) { return trouver(moniteurs, id, "Moniteur"); }

    /** Réservation liée à cet id. */
    public Reservation reservation(Integer id) { return trouver(reservations, id, "Réservation"); }

    /** Tranche de paiement liée à cet id. */
    public TranchePaiement tranche(Integer id) { return trouver(tranches, id, "Tranche de paiement"); }

    /** Quiz lié à cet id. */
    public Quiz quiz(Integer id) { return trouver(quiz, id, "Quiz"); }

    /** Question liée à cet id. */
    public Question question(Integer id) { return trouver(questions, id, "Question"); }

    /** Recherche commune : null si l'id est absent, erreur 400 « (nom) introuvable » si l'id est inconnu. */
    private static <T> T trouver(JpaRepository<T, Integer> repository, Integer id, String nom) {
        return id == null ? null : repository.findById(id)
                .orElseThrow(() -> new BusinessException(nom + " introuvable.", HttpStatus.BAD_REQUEST));
    }
}
