package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenRequest;
import tn.fst.autoecole1.service.GestionExamenService;

import java.util.List;

/** Sessions d'examen : consultation libre, écriture réservée à l'administrateur. */
@RestController
@RequestMapping("/api/exams")
@CrossOrigin(origins = "*")
public class ExamenController {

    private final GestionExamenService gestionExamen;

    public ExamenController(GestionExamenService gestionExamen) {
        this.gestionExamen = gestionExamen;
    }

    @GetMapping
    public List<ExamenDto> lister() {
        return gestionExamen.lister();
    }

    @GetMapping("/{id}")
    public ExamenDto detail(@PathVariable Integer id) {
        return gestionExamen.detail(id);
    }

    @PostMapping
    public ResponseEntity<ExamenDto> creer(@RequestBody ExamenRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gestionExamen.creer(request));
    }

    @PutMapping("/{id}")
    public ExamenDto modifier(@PathVariable Integer id, @RequestBody ExamenRequest request) {
        return gestionExamen.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        gestionExamen.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
