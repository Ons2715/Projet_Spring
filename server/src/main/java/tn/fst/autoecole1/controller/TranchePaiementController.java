package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementRequest;
import tn.fst.autoecole1.service.TranchePaiementService;

@RestController
@RequestMapping("/api/payment-installments")
@CrossOrigin(origins = "*")
public class TranchePaiementController extends BaseCrudController<TranchePaiementRequest, TranchePaiementDto> {

    public TranchePaiementController(TranchePaiementService service) {
        super(service);
    }
}
