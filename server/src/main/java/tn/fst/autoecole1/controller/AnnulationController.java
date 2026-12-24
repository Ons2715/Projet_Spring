package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ApercuAnnulation;
import tn.fst.autoecole1.dto.finance.FinanceDtos.MotifRequest;
import tn.fst.autoecole1.dto.finance.FinanceDtos.Politique;
import tn.fst.autoecole1.service.GestionAnnulationService;

import java.util.List;

@RestController
@RequestMapping("/api/annulations")
@CrossOrigin(origins = "*")
public class AnnulationController {

    private final GestionAnnulationService gestionAnnulation;

    public AnnulationController(GestionAnnulationService gestionAnnulation) {
        this.gestionAnnulation = gestionAnnulation;
    }

    /** Règles en vigueur (affichage). */
    @GetMapping("/politique")
    public Politique politique() {
        return gestionAnnulation.politique();
    }

    // ---------------------------------------------------------------- Candidat

    @GetMapping("/reservations/{reservationId}/apercu")
    public ApercuAnnulation apercu(@PathVariable Integer reservationId) {
        return gestionAnnulation.apercuCandidat(reservationId);
    }

    @PostMapping("/reservations/{reservationId}/candidat")
    public ResponseEntity<AnnulationDto> annulerParCandidat(@PathVariable Integer reservationId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gestionAnnulation.annulerParCandidat(reservationId));
    }

    @GetMapping("/me")
    public List<AnnulationDto> mesAnnulations() {
        return gestionAnnulation.mesAnnulationsCandidat();
    }

    // ---------------------------------------------------------------- Moniteur

    @PostMapping("/reservations/{reservationId}/moniteur")
    public ResponseEntity<AnnulationDto> annulerParMoniteur(@PathVariable Integer reservationId,
                                                            @RequestBody(required = false) MotifRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestionAnnulation.annulerParMoniteur(reservationId, request));
    }

    @PostMapping("/reservations/{reservationId}/absence")
    public ResponseEntity<AnnulationDto> signalerAbsence(@PathVariable Integer reservationId,
                                                         @RequestBody(required = false) MotifRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestionAnnulation.signalerAbsence(reservationId, request));
    }

    @GetMapping("/moniteur/me")
    public List<AnnulationDto> annulationsMoniteur() {
        return gestionAnnulation.mesAnnulationsMoniteur();
    }

    // ---------------------------------------------------------------- Administrateur

    @GetMapping
    public List<AnnulationDto> toutes() {
        return gestionAnnulation.toutes();
    }

    /** Validation par l'administrateur de l'indemnité du moniteur (créditée sur son portefeuille). */
    @PostMapping("/{annulationId}/indemnite/valider")
    public AnnulationDto validerIndemnite(@PathVariable Integer annulationId) {
        return gestionAnnulation.validerIndemnite(annulationId);
    }
}
