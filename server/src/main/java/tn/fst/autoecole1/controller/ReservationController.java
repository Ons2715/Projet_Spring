package tn.fst.autoecole1.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.CreneauDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCandidatDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCreeDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationMoniteurDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationRequest;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.TarifDto;
import tn.fst.autoecole1.service.GestionAnnulationService;
import tn.fst.autoecole1.service.ReservationService;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class ReservationController {

    private final ReservationService reservationService;
    private final GestionAnnulationService gestionAnnulation;

    public ReservationController(ReservationService reservationService, GestionAnnulationService gestionAnnulation) {
        this.reservationService = reservationService;
        this.gestionAnnulation = gestionAnnulation;
    }

    @GetMapping
    public List<CreneauDto> getAllBookings() {
        return reservationService.creneauxReserves();
    }

    @GetMapping("/me")
    public List<ReservationCandidatDto> getMyBookings() {
        return reservationService.mesReservations();
    }

    @GetMapping("/monitor/me")
    public List<ReservationMoniteurDto> getMonitorBookings() {
        return reservationService.planningMoniteur();
    }

    /** Prix d'une séance pour une durée donnée (affiché avant le paiement). */
    @GetMapping("/tarif")
    public TarifDto getTarif(@RequestParam(defaultValue = "1h") String duration) {
        return reservationService.tarif(duration);
    }

    @GetMapping("/{id}")
    public ReservationDto getBooking(@PathVariable Integer id) {
        return reservationService.detail(id);
    }

    // Pas de "produces" : les erreurs (JSON du GlobalExceptionHandler) doivent rester sérialisables.
    @GetMapping("/{id}/voucher")
    public ResponseEntity<byte[]> downloadVoucher(@PathVariable Integer id) {
        byte[] pdf = reservationService.voucher(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"voucher-EDUCAR-" + id + ".pdf\"")
                .body(pdf);
    }

    @PostMapping
    public ResponseEntity<ReservationCreeDto> createBooking(@RequestBody ReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.reserver(request));
    }

    @PutMapping("/{id}")
    public ReservationDto updateBooking(@PathVariable Integer id, @RequestBody ReservationRequest request) {
        return reservationService.modifier(id, request);
    }

    /**
     * Ancienne route d'annulation du candidat : la réservation n'est pas supprimée
     * (traçabilité financière), elle suit les règles d'annulation candidat.
     */
    @DeleteMapping("/{id}")
    public AnnulationDto deleteBooking(@PathVariable Integer id) {
        return gestionAnnulation.annulerParCandidat(id);
    }
}
