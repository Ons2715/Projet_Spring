
package tn.fst.autoecole1.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;
import tn.fst.autoecole1.service.DocumentService;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@CrossOrigin(origins = "*")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public List<DocumentDto> getAll() {
        return documentService.lister();
    }

    @GetMapping("/{id}")
    public DocumentDto getById(@PathVariable Integer id) {
        return documentService.detail(id);
    }

    @PostMapping
    public ResponseEntity<DocumentDto> create(
            @Valid @RequestBody DocumentRequest request) {

        DocumentDto document = documentService.creer(request);

        return new ResponseEntity<>(document, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public DocumentDto update(
            @PathVariable Integer id,
            @Valid @RequestBody DocumentRequest request) {

        return documentService.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {

        documentService.supprimer(id);

        return ResponseEntity.noContent().build();
    }
}
