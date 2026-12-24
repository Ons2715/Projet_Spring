package tn.fst.autoecole1.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.HistoriqueDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.MotDePasseRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.StatutRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.TableauDeBordDto;
import tn.fst.autoecole1.dto.commun.MessageDto;
import tn.fst.autoecole1.dto.commun.PageDto;
import tn.fst.autoecole1.service.AdminService;

import java.time.LocalDate;
import java.util.List;

/** Espace administrateur : gestion des comptes et tableau de bord réservations / annulations. */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public List<CompteDto> listUsers() {
        return adminService.listerComptes();
    }

    // Ex. : GET /api/admin/candidats?page=0&size=5&q=ali
    @GetMapping("/candidats")
    public PageDto<CompteDto> listCandidats(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "") String q) {
        return adminService.listerCandidatsPagines(page, size, q);
    }

    @GetMapping("/users/{id}/historique")
    public HistoriqueDto history(@PathVariable Integer id) {
        return adminService.historique(id);
    }

    @PostMapping("/users")
    public ResponseEntity<CompteDto> createUser(@RequestBody CompteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.creerCompte(request));
    }

    @PutMapping("/users/{id}")
    public CompteDto updateUser(@PathVariable Integer id, @RequestBody CompteRequest request) {
        return adminService.modifierCompte(id, request);
    }

    @PatchMapping("/users/{id}/statut")
    public CompteDto setStatus(@PathVariable Integer id, @RequestBody StatutRequest request) {
        return adminService.changerStatut(id, request);
    }

    @PatchMapping("/users/{id}/password")
    public MessageDto resetPassword(@PathVariable Integer id, @RequestBody MotDePasseRequest request) {
        adminService.reinitialiserMotDePasse(id, request);
        return new MessageDto("Mot de passe réinitialisé.");
    }

    @DeleteMapping("/users/{id}")
    public MessageDto deleteUser(@PathVariable Integer id) {
        adminService.supprimerCompte(id);
        return new MessageDto("Compte supprimé.");
    }

    @GetMapping("/dashboard")
    public TableauDeBordDto dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        return adminService.tableauDeBord(du, au);
    }
}
