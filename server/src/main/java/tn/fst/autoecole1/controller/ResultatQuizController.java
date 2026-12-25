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
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizRequest;
import tn.fst.autoecole1.service.ResultatQuizService;

import java.util.List;

@RestController
@RequestMapping("/api/quiz-results")
@CrossOrigin(origins = "*")
public class ResultatQuizController {

    private final ResultatQuizService service;

    public ResultatQuizController(ResultatQuizService service) {
        this.service = service;
    }

    @GetMapping
    public List<ResultatQuizDto> getAll() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public ResultatQuizDto getById(@PathVariable Integer id) {
        return service.detail(id);
    }

    @PostMapping
    public ResponseEntity<ResultatQuizDto> create(@Valid @RequestBody ResultatQuizRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(request));
    }

    @PutMapping("/{id}")
    public ResultatQuizDto update(@PathVariable Integer id, @Valid @RequestBody ResultatQuizRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
