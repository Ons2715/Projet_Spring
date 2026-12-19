package tn.fst.autoecole1.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.service.AdminService;
import tn.fst.autoecole1.service.CurrentUserService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Espace administrateur : gestion des comptes et tableau de bord réservations / annulations. */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AdminService adminService;
    private final CurrentUserService currentUser;

    public AdminController(AdminService adminService, CurrentUserService currentUser) {
        this.adminService = adminService;
        this.currentUser = currentUser;
    }

    @GetMapping("/users")
    public List<Map<String, Object>> listUsers(@RequestHeader(value = "Authorization", required = false) String authorization) {
        currentUser.requireRole(authorization, Role.admin);
        return adminService.listerComptes();
    }

    @GetMapping("/users/{id}/historique")
    public Map<String, Object> history(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Integer id) {
        currentUser.requireRole(authorization, Role.admin);
        return adminService.historique(id);
    }

    @PostMapping("/users")
    public ResponseEntity<Map<String, Object>> createUser(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody AdminService.CompteRequest request) {
        currentUser.requireRole(authorization, Role.admin);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.creerCompte(request));
    }

    @PutMapping("/users/{id}")
    public Map<String, Object> updateUser(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Integer id,
            @RequestBody AdminService.CompteRequest request) {
        currentUser.requireRole(authorization, Role.admin);
        return adminService.modifierCompte(id, request);
    }

    @PatchMapping("/users/{id}/statut")
    public Map<String, Object> setStatus(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Integer id,
            @RequestBody StatutRequest request) {
        Utilisateur admin = currentUser.requireRole(authorization, Role.admin);
        return adminService.changerStatut(id, request != null && request.actif, admin);
    }

    @PatchMapping("/users/{id}/password")
    public Map<String, String> resetPassword(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Integer id,
            @RequestBody PasswordRequest request) {
        currentUser.requireRole(authorization, Role.admin);
        adminService.reinitialiserMotDePasse(id, request == null ? null : request.password);
        return Map.of("message", "Mot de passe réinitialisé.");
    }

    @DeleteMapping("/users/{id}")
    public Map<String, String> deleteUser(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Integer id) {
        Utilisateur admin = currentUser.requireRole(authorization, Role.admin);
        try {
            adminService.supprimerCompte(id, admin);
        } catch (DataIntegrityViolationException e) {
            // Données liées (documents, examens, réclamations...) : la transaction est annulée.
            throw new BusinessException("Ce compte est lié à d'autres données : désactivez-le plutôt "
                    + "que de le supprimer.", HttpStatus.CONFLICT);
        }
        return Map.of("message", "Compte supprimé.");
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        currentUser.requireRole(authorization, Role.admin);
        return adminService.tableauDeBord(du, au);
    }

    public static class StatutRequest {
        public boolean actif;
    }

    public static class PasswordRequest {
        public String password;
    }
}
