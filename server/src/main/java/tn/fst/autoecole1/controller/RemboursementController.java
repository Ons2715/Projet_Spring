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
    public List<RemboursementDto> mesRemboursements(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Utilisateur candidat = currentUser.requireRole(authorization, Role.eleve);
        return remboursementService.duCandidat(candidat.getId());
    }

    @GetMapping
    public List<RemboursementDto> tous(@RequestHeader(value = "Authorization", required = false) String authorization) {
        currentUser.requireRole(authorization, Role.admin);
        return remboursementService.tous();
    }

    /** Relance auprès de la passerelle (remboursement en échec ou en attente). */
    @PostMapping("/{id}/relancer")
    public RemboursementDto relancer(@PathVariable Integer id,
                                     @RequestHeader(value = "Authorization", required = false) String authorization) {
        Utilisateur admin = currentUser.requireRole(authorization, Role.admin);
        return remboursementService.relancer(admin, id);
    }

    /** Confirmation manuelle d'un remboursement réalisé hors passerelle (référence obligatoire). */
    @PostMapping("/{id}/confirmer")
    public RemboursementDto confirmer(@PathVariable Integer id,
                                      @RequestHeader(value = "Authorization", required = false) String authorization,
                                      @RequestBody(required = false) ConfirmationManuelleRequest request) {
        Utilisateur admin = currentUser.requireRole(authorization, Role.admin);
        return remboursementService.confirmerManuellement(admin, id,
                request == null ? null : request.referenceTransaction());
    }
}
