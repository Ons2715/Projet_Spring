package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementRequest;
import tn.fst.autoecole1.service.PaiementService;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaiementController extends BaseCrudController<PaiementRequest, PaiementDto> {

    public PaiementController(PaiementService service) {
        super(service);
    }
}
