package tn.fst.autoecole1.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementRequest;
import tn.fst.autoecole1.service.TranchePaiementService;

import java.util.List;

@RestController
@RequestMapping("/api/payment-installments")
@CrossOrigin(origins = "*")
public class TranchePaiementController {

    private final TranchePaiementService service;

    public TranchePaiementController(TranchePaiementService service) {
        this.service = service;
    }

    @GetMapping
    public List<TranchePaiementDto> getAll() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public TranchePaiementDto getById(@PathVariable Integer id) {
        return service.detail(id);
    }

    @PostMapping
    public ResponseEntity<TranchePaiementDto> create(@Valid @RequestBody TranchePaiementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(request));
    }

    @PutMapping("/{id}")
    public TranchePaiementDto update(@PathVariable Integer id, @Valid @RequestBody TranchePaiementRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
