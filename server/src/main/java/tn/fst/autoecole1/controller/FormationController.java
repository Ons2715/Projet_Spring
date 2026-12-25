package tn.fst.autoecole1.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationRequest;
import tn.fst.autoecole1.service.FormationService;

import java.util.List;

@RestController
@RequestMapping("/api/formations")
@CrossOrigin(origins = "*")
public class FormationController {

    private final FormationService formationService;

    public FormationController(FormationService formationService) {
        this.formationService = formationService;
    }

    @GetMapping
    public List<FormationDto> getAll() {
        return formationService.lister();
    }

    @GetMapping("/{id}")
    public FormationDto getById(@PathVariable Integer id) {
        return formationService.detail(id);
    }

    @PostMapping
    public ResponseEntity<FormationDto> create(@Valid @RequestBody FormationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(formationService.creer(request));
    }

    @PutMapping("/{id}")
    public FormationDto update(@PathVariable Integer id, @Valid @RequestBody FormationRequest request) {
        return formationService.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        formationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    // Exemple : GET /api/formations/page?page=0&size=5&sortBy=nom
    @GetMapping("/page")
    public Page<FormationDto> getPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy) {
        return formationService.paginer(page, size, sortBy);
    }
}
