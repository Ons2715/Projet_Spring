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
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseRequest;
import tn.fst.autoecole1.service.OptionReponseService;

import java.util.List;

@RestController
@RequestMapping("/api/options")
@CrossOrigin(origins = "*")
public class OptionReponseController {

    private final OptionReponseService service;

    public OptionReponseController(OptionReponseService service) {
        this.service = service;
    }

    @GetMapping
    public List<OptionReponseDto> getAll() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public OptionReponseDto getById(@PathVariable Integer id) {
        return service.detail(id);
    }

    @PostMapping
    public ResponseEntity<OptionReponseDto> create(@Valid @RequestBody OptionReponseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(request));
    }

    @PutMapping("/{id}")
    public OptionReponseDto update(@PathVariable Integer id, @Valid @RequestBody OptionReponseRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
