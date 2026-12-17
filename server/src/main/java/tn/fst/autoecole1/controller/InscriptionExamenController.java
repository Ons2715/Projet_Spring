package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.examen.ExamenDtos.*;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.InscriptionExamenService;

import java.util.List;

/**
 * Demandes d'examen du code. Le candidat et l'auteur de la réponse sont TOUJOURS déduits du token :
 * aucun identifiant d'utilisateur n'est lu dans la requête.
 */
@RestController
@RequestMapping("/api/exam-registrations")
@CrossOrigin(origins = "*")
public class InscriptionExamenController {

    private final CurrentUserService currentUser;
    private final InscriptionExamenService inscriptionService;

    public InscriptionExamenController(CurrentUserService currentUser, InscriptionExamenService inscriptionService) {
        this.currentUser = currentUser;
        this.inscriptionService = inscriptionService;
    }

    // ---------------------------------------------------------------- Candidat

    @GetMapping("/sessions-code")
    public List<SessionCodeDto> sessionsCode(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return inscriptionService.sessionsCode(currentUser.requireRole(authorization, Role.eleve));
    }

    @GetMapping("/me")
    public List<InscriptionExamenDto> mesDemandes(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return inscriptionService.duCandidat(currentUser.requireRole(authorization, Role.eleve));
    }

    @PostMapping
    public ResponseEntity<InscriptionExamenDto> demander(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody DemandeRequest request) {
        Utilisateur candidat = currentUser.requireRole(authorization, Role.eleve);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inscriptionService.demander(candidat, request.examenId()));
    }

    // ---------------------------------------------------------------- Administrateur / moniteur

    @GetMapping("/en-attente")
    public List<InscriptionExamenDto> demandesEnAttente(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        currentUser.requireAdminOuMoniteur(authorization);
        return inscriptionService.demandesEnAttente();
    }

    @PatchMapping("/{id}/confirmer")
    public InscriptionExamenDto confirmer(
            @PathVariable Integer id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return inscriptionService.confirmer(currentUser.requireAdminOuMoniteur(authorization), id);
    }

    @PatchMapping("/{id}/refuser")
    public InscriptionExamenDto refuser(
            @PathVariable Integer id,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) RefusRequest request) {
        Utilisateur auteur = currentUser.requireAdminOuMoniteur(authorization);
        return inscriptionService.refuser(auteur, id, request == null ? null : request.motif());
    }

    // ---------------------------------------------------------------- Administrateur

    @PatchMapping("/{id}/resultat")
    public InscriptionExamenDto enregistrerResultat(
            @PathVariable Integer id,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody ResultatRequest request) {
        currentUser.requireRole(authorization, Role.admin);
        return inscriptionService.enregistrerResultat(id, request);
    }
}
