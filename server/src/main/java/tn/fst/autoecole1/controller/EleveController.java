package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.formation.FormationDtos.ChoixFormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.ChoixFormationRequest;
import tn.fst.autoecole1.dto.moniteur.CandidatDto;
import tn.fst.autoecole1.service.EleveService;

import java.util.List;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "*")
public class EleveController {

    private final EleveService eleveService;

    public EleveController(EleveService eleveService) {
        this.eleveService = eleveService;
    }

    @GetMapping("/monitor/me")
    public List<CandidatDto> getMyCandidates() {
        return eleveService.mesCandidats();
    }

    @PutMapping("/{eleveId}/formation")
    public ChoixFormationDto choisirFormation(@PathVariable Integer eleveId,
                                              @RequestBody ChoixFormationRequest request) {
        return eleveService.choisirFormation(eleveId, request);
    }
}
