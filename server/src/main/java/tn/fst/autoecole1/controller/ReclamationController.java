package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.reclamation.ReclamationDto;
import tn.fst.autoecole1.dto.reclamation.ReclamationRequest;
import tn.fst.autoecole1.dto.reclamation.ReclamationStatutDto;
import tn.fst.autoecole1.service.ReclamationService;

import java.util.List;

@RestController
@RequestMapping("/api/reclamations")
@CrossOrigin(origins = "*")
public class ReclamationController {

    private final ReclamationService reclamationService;

    public ReclamationController(ReclamationService reclamationService) {
        this.reclamationService = reclamationService;
    }

    @GetMapping
    public List<ReclamationDto> getAll() {
        return reclamationService.toutes();
    }

    @PostMapping
    public ResponseEntity<ReclamationDto> create(@RequestBody ReclamationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reclamationService.creer(request));
    }

    @PatchMapping("/{id}/traiter")
    public ReclamationStatutDto treat(@PathVariable Integer id) {
        return reclamationService.traiter(id);
    }
}
