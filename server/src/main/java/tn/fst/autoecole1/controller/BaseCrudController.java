package tn.fst.autoecole1.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.fst.autoecole1.service.crud.CrudOperations;

import java.util.List;

/** Routes CRUD communes : reçoit un DTO de requête Q et renvoie un DTO de réponse R. */
public abstract class BaseCrudController<Q, R> {

    private final CrudOperations<Q, R> crudService;

    protected BaseCrudController(CrudOperations<Q, R> crudService) {
        this.crudService = crudService;
    }

    @GetMapping
    public List<R> getAll() {
        return crudService.lister();
    }

    @GetMapping("/{id}")
    public R getById(@PathVariable Integer id) {
        return crudService.detail(id);
    }

    @PostMapping
    public ResponseEntity<R> create(@Valid @RequestBody Q request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(crudService.creer(request));
    }

    @PutMapping("/{id}")
    public R update(@PathVariable Integer id, @Valid @RequestBody Q request) {
        return crudService.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        crudService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
