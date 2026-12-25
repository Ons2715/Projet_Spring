package tn.fst.autoecole1.service;

import java.time.LocalDate;
import java.util.List;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.HistoriqueDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.MotDePasseRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.StatutRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.TableauDeBordDto;
import tn.fst.autoecole1.dto.commun.PageDto;

public interface AdminService {

    /** Tous les comptes, du plus récent au plus ancien (administrateur). */
    List<CompteDto> listerComptes();

    /** Une page de candidats, avec un filtre optionnel sur le nom ou l'email. */
    PageDto<CompteDto> listerCandidatsPagines(int page, int size, String recherche);

    /** Historique des séances et des examens d'un candidat ou d'un moniteur. */
    HistoriqueDto historique(Integer id);

    /** Crée un compte candidat ou moniteur avec son profil. */
    CompteDto creerCompte(CompteRequest request);

    /** Modifie un compte ; un champ absent de la requête reste inchangé. */
    CompteDto modifierCompte(Integer id, CompteRequest request);

    /** Active ou désactive un compte. */
    CompteDto changerStatut(Integer id, StatutRequest request);

    /** Remplace le mot de passe d'un compte et déconnecte son utilisateur. */
    void reinitialiserMotDePasse(Integer id, MotDePasseRequest request);

    /** Supprime un compte qui n'a ni réservation ni paiement. */
    void supprimerCompte(Integer id);

    /** Statistiques des réservations et des annulations entre deux dates (30 derniers jours par défaut). */
    TableauDeBordDto tableauDeBord(LocalDate du, LocalDate au);
}
