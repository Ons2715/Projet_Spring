package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ValidationRequest;
import tn.fst.autoecole1.service.ReservationService;
import tn.fst.autoecole1.service.SeanceValidationService;

/** Validation de présence par le moniteur : QR code du voucher ou code à 6 chiffres. */
@RestController
@RequestMapping("/api/validations")
@CrossOrigin(origins = "*")
public class ValidationSeanceController {

    private final ReservationService reservationService;

    public ValidationSeanceController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    public SeanceValidationService.Resultat valider(@RequestBody(required = false) ValidationRequest request) {
        return reservationService.validerPresence(request);
    }
}
