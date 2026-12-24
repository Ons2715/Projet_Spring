package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.moniteur.MoniteurAssigneDto;
import tn.fst.autoecole1.service.MoniteurService;

@RestController
@RequestMapping("/api/monitors")
@CrossOrigin(origins = "*")
public class MoniteurController {

    private final MoniteurService moniteurService;

    public MoniteurController(MoniteurService moniteurService) {
        this.moniteurService = moniteurService;
    }

    @GetMapping("/me/assigned")
    public MoniteurAssigneDto getAssignedMonitor() {
        return moniteurService.moniteurAssigne();
    }
}
