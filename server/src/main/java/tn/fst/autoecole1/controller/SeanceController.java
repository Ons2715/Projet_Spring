package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceDto;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceRequest;
import tn.fst.autoecole1.service.SeanceService;

@RestController
@RequestMapping("/api/sessions")
@CrossOrigin(origins = "*")
public class SeanceController extends BaseCrudController<SeanceRequest, SeanceDto> {

    public SeanceController(SeanceService service) {
        super(service);
    }
}
