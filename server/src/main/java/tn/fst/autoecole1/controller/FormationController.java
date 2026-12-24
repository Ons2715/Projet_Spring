package tn.fst.autoecole1.controller;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationRequest;
import tn.fst.autoecole1.service.FormationService;

@RestController
@RequestMapping("/api/formations")
@CrossOrigin(origins = "*")
public class FormationController extends BaseCrudController<FormationRequest, FormationDto> {

    private final FormationService formationService;

    public FormationController(FormationService formationService) {
        super(formationService);
        this.formationService = formationService;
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
