package tn.fst.autoecole1.service;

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
public class GestionExamenService {

    private final CurrentUserService currentUser;
    private final ExamenService examenService;
    private final InscriptionExamenService inscriptionService;

    public GestionExamenService(CurrentUserService currentUser, ExamenService examenService,
                                InscriptionExamenService inscriptionService) {
        this.currentUser = currentUser;
        this.examenService = examenService;
        this.inscriptionService = inscriptionService;
    }

    // ---------------------------------------------------------------- Sessions (écriture : administrateur)

    public List<ExamenDto> lister() {
        return examenService.lister();
    }

    public ExamenDto detail(Integer id) {
        return examenService.detail(id);
    }

    public ExamenDto creer(ExamenRequest request) {
        currentUser.requireRole(Role.admin);
        return examenService.creer(request);
    }

    public ExamenDto modifier(Integer id, ExamenRequest request) {
        currentUser.requireRole(Role.admin);
        return examenService.modifier(id, request);
    }

    public void supprimer(Integer id) {
        currentUser.requireRole(Role.admin);
        examenService.supprimer(id);
    }

    // ---------------------------------------------------------------- Demandes du candidat

    public List<SessionCodeDto> sessionsCode() {
        return inscriptionService.sessionsCode(currentUser.requireRole(Role.eleve));
    }

    public List<InscriptionExamenDto> mesDemandes() {
        return inscriptionService.duCandidat(currentUser.requireRole(Role.eleve));
    }

    public InscriptionExamenDto demander(DemandeRequest request) {
        return inscriptionService.demander(currentUser.requireRole(Role.eleve),
                request == null ? null : request.examenId());
    }

    public byte[] convocation(Integer id) {
        return inscriptionService.convocation(currentUser.requireRole(Role.eleve), id);
    }

    // ---------------------------------------------------------------- Réponses (administrateur / moniteur)

    public List<InscriptionExamenDto> demandesEnAttente() {
        currentUser.requireAdminOuMoniteur();
        return inscriptionService.demandesEnAttente();
    }

    public InscriptionExamenDto confirmer(Integer id) {
        return inscriptionService.confirmer(currentUser.requireAdminOuMoniteur(), id);
    }

    public InscriptionExamenDto refuser(Integer id, RefusRequest request) {
        return inscriptionService.refuser(currentUser.requireAdminOuMoniteur(), id,
                request == null ? null : request.motif());
    }

    public InscriptionExamenDto enregistrerResultat(Integer id, ResultatRequest request) {
        currentUser.requireRole(Role.admin);
        return inscriptionService.enregistrerResultat(id, request);
    }
}
