package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.*;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.PortefeuilleService;

import java.util.List;

@RestController
@RequestMapping("/api/portefeuilles")
@CrossOrigin(origins = "*")
public class PortefeuilleController {

    private final CurrentUserService currentUser;
    private final PortefeuilleService portefeuilleService;

    public PortefeuilleController(CurrentUserService currentUser, PortefeuilleService portefeuilleService) {
        this.currentUser = currentUser;
        this.portefeuilleService = portefeuilleService;
    }

    /** Portefeuille du moniteur connecté UNIQUEMENT (aucun identifiant accepté en paramètre). */
    @GetMapping("/me")
    public PortefeuilleDetail monPortefeuille() {
        Utilisateur moniteur = currentUser.requireRole(Role.moniteur);
        return portefeuilleService.detail(moniteur.getId());
    }

    @GetMapping
    public List<PortefeuilleDto> tous() {
        currentUser.requireRole(Role.admin);
        return portefeuilleService.tous();
    }

    @GetMapping("/versements")
    public List<VersementDto> versements() {
        currentUser.requireRole(Role.admin);
        return portefeuilleService.tousLesVersements();
    }

    @GetMapping("/{moniteurId}")
    public PortefeuilleDetail detail(@PathVariable Integer moniteurId) {
        currentUser.requireRole(Role.admin);
        return portefeuilleService.detail(moniteurId);
    }

    @PostMapping("/{moniteurId}/versements")
    public ResponseEntity<VersementDto> enregistrerVersement(
            @PathVariable Integer moniteurId,
            @RequestBody VersementRequest request) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(portefeuilleService.enregistrerVersement(admin, moniteurId, request));
    }
}
