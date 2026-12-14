package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.SeanceValidationService;

/** Validation de présence par le moniteur : QR code du voucher ou code à 6 chiffres. */
@RestController
@RequestMapping("/api/validations")
@CrossOrigin(origins = "*")
public class ValidationSeanceController {

    private final CurrentUserService currentUser;
    private final SeanceValidationService validationService;

    public ValidationSeanceController(CurrentUserService currentUser, SeanceValidationService validationService) {
        this.currentUser = currentUser;
        this.validationService = validationService;
    }

    public record ValidationRequest(String qr, String code) { }

    @PostMapping
    public SeanceValidationService.Resultat valider(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) ValidationRequest request) {
        Utilisateur moniteur = currentUser.requireRole(authorization, Role.moniteur);
        return validationService.valider(moniteur,
                request == null ? null : request.qr(),
                request == null ? null : request.code());
    }
}
