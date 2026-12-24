package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.PortefeuilleDetail;
import tn.fst.autoecole1.dto.finance.FinanceDtos.PortefeuilleDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.VersementDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.VersementRequest;
import tn.fst.autoecole1.service.GestionFinanceService;

import java.util.List;

@RestController
@RequestMapping("/api/portefeuilles")
@CrossOrigin(origins = "*")
public class PortefeuilleController {

    private final GestionFinanceService gestionFinance;

    public PortefeuilleController(GestionFinanceService gestionFinance) {
        this.gestionFinance = gestionFinance;
    }

    /** Portefeuille du moniteur connecté UNIQUEMENT (aucun identifiant accepté en paramètre). */
    @GetMapping("/me")
    public PortefeuilleDetail monPortefeuille() {
        return gestionFinance.monPortefeuille();
    }

    @GetMapping
    public List<PortefeuilleDto> tous() {
        return gestionFinance.portefeuilles();
    }

    @GetMapping("/versements")
    public List<VersementDto> versements() {
        return gestionFinance.versements();
    }

    @GetMapping("/{moniteurId}")
    public PortefeuilleDetail detail(@PathVariable Integer moniteurId) {
        return gestionFinance.portefeuille(moniteurId);
    }

    @PostMapping("/{moniteurId}/versements")
    public ResponseEntity<VersementDto> enregistrerVersement(@PathVariable Integer moniteurId,
                                                             @RequestBody VersementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestionFinance.enregistrerVersement(moniteurId, request));
    }
}
