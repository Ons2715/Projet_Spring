package tn.fst.autoecole1.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.examen.ExamenDtos.*;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.ExamenVoucherPdfService;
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
    public List<SessionCodeDto> sessionsCode() {
        return inscriptionService.sessionsCode(currentUser.requireRole(Role.eleve));
    }

    @GetMapping("/me")
    public List<InscriptionExamenDto> mesDemandes() {
        return inscriptionService.duCandidat(currentUser.requireRole(Role.eleve));
    }

    @PostMapping
    public ResponseEntity<InscriptionExamenDto> demander(
            @RequestBody DemandeRequest request) {
        Utilisateur candidat = currentUser.requireRole(Role.eleve);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inscriptionService.demander(candidat, request.examenId()));
    }

    // Pas de "produces" : les erreurs (JSON du GlobalExceptionHandler) doivent rester sérialisables.
    @GetMapping("/{id}/voucher")
    public ResponseEntity<byte[]> convocation(
            @PathVariable Integer id) {
        byte[] pdf = inscriptionService.convocation(currentUser.requireRole(Role.eleve), id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"convocation-" + ExamenVoucherPdfService.reference(id) + ".pdf\"")
                .body(pdf);
    }

    // ---------------------------------------------------------------- Administrateur / moniteur

    @GetMapping("/en-attente")
    public List<InscriptionExamenDto> demandesEnAttente() {
        currentUser.requireAdminOuMoniteur();
        return inscriptionService.demandesEnAttente();
    }

    @PatchMapping("/{id}/confirmer")
    public InscriptionExamenDto confirmer(
            @PathVariable Integer id) {
        return inscriptionService.confirmer(currentUser.requireAdminOuMoniteur(), id);
    }

    @PatchMapping("/{id}/refuser")
    public InscriptionExamenDto refuser(
            @PathVariable Integer id,
            @RequestBody(required = false) RefusRequest request) {
        Utilisateur auteur = currentUser.requireAdminOuMoniteur();
        return inscriptionService.refuser(auteur, id, request == null ? null : request.motif());
    }

    // ---------------------------------------------------------------- Administrateur

    @PatchMapping("/{id}/resultat")
    public InscriptionExamenDto enregistrerResultat(
            @PathVariable Integer id,
            @RequestBody ResultatRequest request) {
        currentUser.requireRole(Role.admin);
        return inscriptionService.enregistrerResultat(id, request);
    }
}
