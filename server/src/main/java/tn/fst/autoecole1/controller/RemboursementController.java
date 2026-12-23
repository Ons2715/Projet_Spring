package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ConfirmationManuelleRequest;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.RemboursementService;

import java.util.List;

@RestController
@RequestMapping("/api/remboursements")
@CrossOrigin(origins = "*")
public class RemboursementController {

    private final CurrentUserService currentUser;
    private final RemboursementService remboursementService;

    public RemboursementController(CurrentUserService currentUser, RemboursementService remboursementService) {
        this.currentUser = currentUser;
        this.remboursementService = remboursementService;
    }

    /** Historique des remboursements du candidat connecté. */
    @GetMapping("/me")
    public List<RemboursementDto> mesRemboursements() {
        Utilisateur candidat = currentUser.requireRole(Role.eleve);
        return remboursementService.duCandidat(candidat.getId());
    }

    /** Remboursements d'un candidat donné (fiche candidat de l'administrateur). */
    @GetMapping("/eleve/{eleveId}")
    public List<RemboursementDto> duCandidat(@PathVariable Integer eleveId) {
        currentUser.requireRole(Role.admin);
        return remboursementService.duCandidat(eleveId);
    }

    @GetMapping
    public List<RemboursementDto> tous() {
        currentUser.requireRole(Role.admin);
        return remboursementService.tous();
    }

    /** Validation par l'administrateur : le remboursement en attente est exécuté via la passerelle. */
    @PostMapping("/{id}/valider")
    public RemboursementDto valider(@PathVariable Integer id) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        return remboursementService.relancer(admin, id);
    }

    /** Relance auprès de la passerelle (remboursement en échec ou en attente). */
    @PostMapping("/{id}/relancer")
    public RemboursementDto relancer(@PathVariable Integer id) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        return remboursementService.relancer(admin, id);
    }

    /** Confirmation manuelle d'un remboursement réalisé hors passerelle (référence obligatoire). */
    @PostMapping("/{id}/confirmer")
    public RemboursementDto confirmer(@PathVariable Integer id,
                                      @RequestBody(required = false) ConfirmationManuelleRequest request) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        return remboursementService.confirmerManuellement(admin, id,
                request == null ? null : request.referenceTransaction());
    }
}
