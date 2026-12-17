package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenRequest;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.ExamenService;

import java.util.List;

/** Sessions d'examen : consultation libre, écriture réservée à l'administrateur. */
@RestController
@RequestMapping("/api/exams")
@CrossOrigin(origins = "*")
public class ExamenController {

    private final CurrentUserService currentUser;
    private final ExamenService examenService;

    public ExamenController(CurrentUserService currentUser, ExamenService examenService) {
        this.currentUser = currentUser;
        this.examenService = examenService;
    }

    @GetMapping
    public List<ExamenDto> lister() {
        return examenService.lister();
    }

    @GetMapping("/{id}")
    public ExamenDto detail(@PathVariable Integer id) {
        return examenService.detail(id);
    }

    @PostMapping
    public ResponseEntity<ExamenDto> creer(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody ExamenRequest request) {
        currentUser.requireRole(authorization, Role.admin);
        return ResponseEntity.status(HttpStatus.CREATED).body(examenService.creer(request));
    }

    @PutMapping("/{id}")
    public ExamenDto modifier(@PathVariable Integer id,
                              @RequestHeader(value = "Authorization", required = false) String authorization,
                              @RequestBody ExamenRequest request) {
        currentUser.requireRole(authorization, Role.admin);
        return examenService.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(
            @PathVariable Integer id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        currentUser.requireRole(authorization, Role.admin);
        examenService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
