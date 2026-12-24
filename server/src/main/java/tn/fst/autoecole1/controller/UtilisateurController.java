package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.commun.MessageDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilDto;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.MotDePasseRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.PhotoRequest;
import tn.fst.autoecole1.dto.utilisateur.ProfilRequests.ProfilRequest;
import tn.fst.autoecole1.service.UtilisateurService;

/** Compte de l'utilisateur connecté (la gestion des comptes est dans AdminController). */
@RestController
@RequestMapping("/api/users/me")
@CrossOrigin(origins = "*")
public class UtilisateurController {

    private final UtilisateurService utilisateurService;

    public UtilisateurController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    @GetMapping
    public ProfilDto getMyProfile() {
        return utilisateurService.monProfil();
    }

    @PatchMapping
    public ProfilDto updateMyProfile(@RequestBody ProfilRequest request) {
        return utilisateurService.modifierMonProfil(request);
    }

    @PatchMapping("/photo")
    public ProfilDto updateMyPhoto(@RequestBody PhotoRequest request) {
        return utilisateurService.modifierMaPhoto(request);
    }

    /** Étape 1 du changement de mot de passe : envoie un code à l'email du compte connecté. */
    @PostMapping("/password/code")
    public MessageDto requestPasswordCode() {
        return utilisateurService.demanderCodeMotDePasse();
    }

    /** Étape 2 : vérifie le code reçu par email et enregistre le nouveau mot de passe. */
    @PostMapping("/password")
    public MessageDto changeMyPassword(@RequestBody MotDePasseRequest request) {
        return utilisateurService.changerMotDePasse(request);
    }
}
