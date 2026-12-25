package tn.fst.autoecole1.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.dto.examen.ExamenDtos.DemandeRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.InscriptionExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.RefusRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ResultatRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.SessionCodeDto;

import java.util.List;

/**
 * Sessions et demandes d'examen de l'utilisateur connecté : vérifie son rôle, puis délègue.
 * Le candidat et l'auteur d'une réponse sont TOUJOURS déduits du token.
 *
 * <p>Volontairement non transactionnel : l'utilisateur est lu AVANT la transaction du service appelé,
 * dont les verrous (places, demandes du candidat) doivent précéder toute autre lecture.
 */
@Service
@RequiredArgsConstructor
public class GestionExamenService {

    private final CurrentUserService currentUser;
    private final ExamenService examenService;
    private final InscriptionExamenService inscriptionService;

    // ---------------------------------------------------------------- Sessions (écriture : administrateur)

    /** Toutes les sessions d'examen (aucun rôle exigé ici). */
    public List<ExamenDto> lister() {
        return examenService.lister();
    }

    /** Une session d'examen (aucun rôle exigé ici). */
    public ExamenDto detail(Integer id) {
        return examenService.detail(id);
    }

    /** Crée une session d'examen (administrateur). */
    public ExamenDto creer(ExamenRequest request) {
        currentUser.requireRole(Role.admin);
        return examenService.creer(request);
    }

    /** Modifie une session d'examen (administrateur). */
    public ExamenDto modifier(Integer id, ExamenRequest request) {
        currentUser.requireRole(Role.admin);
        return examenService.modifier(id, request);
    }

    /** Supprime une session d'examen (administrateur). */
    public void supprimer(Integer id) {
        currentUser.requireRole(Role.admin);
        examenService.supprimer(id);
    }

    // ---------------------------------------------------------------- Demandes du candidat

    /** Sessions du code à venir, avec le statut du candidat connecté pour chacune. */
    public List<SessionCodeDto> sessionsCode() {
        return inscriptionService.sessionsCode(currentUser.requireRole(Role.eleve));
    }

    /** Demandes d'examen du candidat connecté. */
    public List<InscriptionExamenDto> mesDemandes() {
        return inscriptionService.duCandidat(currentUser.requireRole(Role.eleve));
    }

    /** Demande d'inscription du candidat connecté à une session du code. */
    public InscriptionExamenDto demander(DemandeRequest request) {
        return inscriptionService.demander(currentUser.requireRole(Role.eleve),
                request == null ? null : request.examenId());
    }

    /** Convocation PDF du candidat connecté. */
    public byte[] convocation(Integer id) {
        return inscriptionService.convocation(currentUser.requireRole(Role.eleve), id);
    }

    // ---------------------------------------------------------------- Réponses (administrateur / moniteur)

    /** Demandes en attente d'une réponse (administrateur ou moniteur). */
    public List<InscriptionExamenDto> demandesEnAttente() {
        currentUser.requireAdminOuMoniteur();
        return inscriptionService.demandesEnAttente();
    }

    /** Accepte une demande ; l'auteur de la réponse est l'utilisateur connecté. */
    public InscriptionExamenDto confirmer(Integer id) {
        return inscriptionService.confirmer(currentUser.requireAdminOuMoniteur(), id);
    }

    /** Refuse une demande avec un motif ; l'auteur de la réponse est l'utilisateur connecté. */
    public InscriptionExamenDto refuser(Integer id, RefusRequest request) {
        return inscriptionService.refuser(currentUser.requireAdminOuMoniteur(), id,
                request == null ? null : request.motif());
    }

    /** Enregistre la présence ou le résultat d'un candidat (administrateur). */
    public InscriptionExamenDto enregistrerResultat(Integer id, ResultatRequest request) {
        currentUser.requireRole(Role.admin);
        return inscriptionService.enregistrerResultat(id, request);
    }
}
