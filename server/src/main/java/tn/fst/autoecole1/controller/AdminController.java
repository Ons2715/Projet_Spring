package tn.fst.autoecole1.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteDto;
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
    public List<CompteDto> listUsers() {
        currentUser.requireRole(Role.admin);
        return adminService.listerComptes();
    }

    // Ex. : GET /api/admin/candidats?page=0&size=5&q=ali
    @GetMapping("/candidats")
    public Map<String, Object> listCandidats(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "") String q) {
        currentUser.requireRole(Role.admin);
        return adminService.listerCandidatsPagines(page, size, q);
    }

    @GetMapping("/users/{id}/historique")
    public Map<String, Object> history(
            @PathVariable Integer id) {
        currentUser.requireRole(Role.admin);
        return adminService.historique(id);
    }

    @PostMapping("/users")
    public ResponseEntity<CompteDto> createUser(
            @RequestBody AdminService.CompteRequest request) {
        currentUser.requireRole(Role.admin);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.creerCompte(request));
    }

    @PutMapping("/users/{id}")
    public CompteDto updateUser(
            @PathVariable Integer id,
            @RequestBody AdminService.CompteRequest request) {
        currentUser.requireRole(Role.admin);
        return adminService.modifierCompte(id, request);
    }

    @PatchMapping("/users/{id}/statut")
    public CompteDto setStatus(
            @PathVariable Integer id,
            @RequestBody StatutRequest request) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        return adminService.changerStatut(id, request != null && request.actif, admin);
    }

    @PatchMapping("/users/{id}/password")
    public Map<String, String> resetPassword(
            @PathVariable Integer id,
            @RequestBody PasswordRequest request) {
        currentUser.requireRole(Role.admin);
        adminService.reinitialiserMotDePasse(id, request == null ? null : request.password);
        return Map.of("message", "Mot de passe réinitialisé.");
    }

    @DeleteMapping("/users/{id}")
    public Map<String, String> deleteUser(
            @PathVariable Integer id) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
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
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        currentUser.requireRole(Role.admin);
        return adminService.tableauDeBord(du, au);
    }

    public static class StatutRequest {
        public boolean actif;
    }

    public static class PasswordRequest {
        public String password;
    }
}
