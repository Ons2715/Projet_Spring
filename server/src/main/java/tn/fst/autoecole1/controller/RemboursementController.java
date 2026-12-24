package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ConfirmationManuelleRequest;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import tn.fst.autoecole1.service.GestionFinanceService;

import java.util.List;

@RestController
@RequestMapping("/api/remboursements")
@CrossOrigin(origins = "*")
public class RemboursementController {

    private final GestionFinanceService gestionFinance;

    public RemboursementController(GestionFinanceService gestionFinance) {
        this.gestionFinance = gestionFinance;
    }

    /** Historique des remboursements du candidat connecté. */
    @GetMapping("/me")
    public List<RemboursementDto> mesRemboursements() {
        return gestionFinance.mesRemboursements();
    }

    /** Remboursements d'un candidat donné (fiche candidat de l'administrateur). */
    @GetMapping("/eleve/{eleveId}")
    public List<RemboursementDto> duCandidat(@PathVariable Integer eleveId) {
        return gestionFinance.remboursementsDuCandidat(eleveId);
    }

    @GetMapping
    public List<RemboursementDto> tous() {
        return gestionFinance.remboursements();
    }

    /** Validation par l'administrateur : le remboursement en attente est exécuté via la passerelle. */
    @PostMapping("/{id}/valider")
    public RemboursementDto valider(@PathVariable Integer id) {
        return gestionFinance.executerRemboursement(id);
    }

    /** Relance auprès de la passerelle (remboursement en échec ou en attente). */
    @PostMapping("/{id}/relancer")
    public RemboursementDto relancer(@PathVariable Integer id) {
        return gestionFinance.executerRemboursement(id);
    }

    /** Confirmation manuelle d'un remboursement réalisé hors passerelle (référence obligatoire). */
    @PostMapping("/{id}/confirmer")
    public RemboursementDto confirmer(@PathVariable Integer id,
                                      @RequestBody(required = false) ConfirmationManuelleRequest request) {
        return gestionFinance.confirmerRemboursement(id, request);
    }
}
