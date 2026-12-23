package tn.fst.autoecole1.controller;

import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.service.FormationService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/formations")
@CrossOrigin(origins = "*")
public class FormationController extends BaseCrudController<Formation> {

    private final FormationService formationService;

    public FormationController(FormationService formationService) {
        super(Formation.class);
        this.formationService = formationService;
    }

    // Exemple : GET /api/formations/page?page=0&size=5&sortBy=nom
    @GetMapping("/page")
    public Page<Formation> getPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy) {
        return formationService.getFormationsPaginees(page, size, sortBy);
    }
}