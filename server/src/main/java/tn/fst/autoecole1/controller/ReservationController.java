package tn.fst.autoecole1.controller;

import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.repository.AnnulationRepository;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.MoniteurRepository;
import tn.fst.autoecole1.repository.ReservationRepository;
import tn.fst.autoecole1.service.VoucherPdfService;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.GestionAnnulationService;
import tn.fst.autoecole1.service.PaiementSeanceService;
import tn.fst.autoecole1.service.PolitiqueAnnulation;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.security.SecureRandom;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class ReservationController {
    private static final SecureRandom VALIDATION_CODE_RANDOM = new SecureRandom();

    private final ReservationRepository reservationRepository;
    private final EleveRepository eleveRepository;
    private final MoniteurRepository moniteurRepository;
    private final VoucherPdfService voucherPdfService;
    private final PaiementSeanceService paiementSeanceService;
    private final GestionAnnulationService gestionAnnulationService;
    private final CurrentUserService currentUserService;
    private final AnnulationRepository annulationRepository;
    private final PolitiqueAnnulation politiqueAnnulation;
    private final Clock clock;

    public ReservationController(
            ReservationRepository reservationRepository,
            EleveRepository eleveRepository,
            MoniteurRepository moniteurRepository,
            VoucherPdfService voucherPdfService,
            PaiementSeanceService paiementSeanceService,
            GestionAnnulationService gestionAnnulationService,
            CurrentUserService currentUserService,
            AnnulationRepository annulationRepository,
            PolitiqueAnnulation politiqueAnnulation,
            Clock clock) {
        this.reservationRepository = reservationRepository;
        this.eleveRepository = eleveRepository;
        this.moniteurRepository = moniteurRepository;
        this.voucherPdfService = voucherPdfService;
        this.paiementSeanceService = paiementSeanceService;
        this.gestionAnnulationService = gestionAnnulationService;
        this.currentUserService = currentUserService;
        this.annulationRepository = annulationRepository;
        this.politiqueAnnulation = politiqueAnnulation;
        this.clock = clock;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllBookings() {
        if (currentUserService.currentUserId() == null) {
            return unauthorized();
        }

        List<Map<String, Object>> bookings = reservationRepository
                .findAllBookingSlots()
                .stream()
                .map(this::toSlotResponse)
                .toList();
        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMyBookings() {
        Integer userId = currentUserService.currentUserId();
        if (userId == null) {
            return unauthorized();
        }

        // Date d'annulation de chaque séance annulée, pour l'afficher dans l'historique du candidat.
        Map<Integer, LocalDateTime> datesAnnulation = annulationRepository.findByEleveId(userId)
                .stream()
                .filter(annulation -> annulation.getDateAnnulation() != null)
                .collect(Collectors.toMap(
                        annulation -> annulation.getReservation().getId(),
                        Annulation::getDateAnnulation,
                        (premiere, seconde) -> premiere));

        return ResponseEntity.ok(
                reservationRepository.findByEleveIdOrderByDateReservation(userId)
                        .stream()
                        .map(reservation -> {
                            Map<String, Object> response = toResponse(reservation);
                            response.put("date_annulation", datesAnnulation.get(reservation.getId()));
                            return response;
                        })
                        .toList()
        );
    }

    @GetMapping("/monitor/me")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMonitorBookings() {
        Integer userId = currentUserService.currentUserId();
        if (userId == null) {
            return unauthorized();
        }

        Moniteur monitor = moniteurRepository.findById(userId).orElse(null);
        if (monitor == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Cette page est reservee aux moniteurs."));
        }

        return ResponseEntity.ok(reservationRepository
                .findByMoniteurIdOrderByDateReservation(monitor.getId())
                .stream()
                .map(this::toMonitorResponse)
                .toList());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> createBooking(
            @RequestBody CreateBookingRequest request) {
        Integer userId = currentUserService.currentUserId();
        if (userId == null) {
            return unauthorized();
        }

        String validationError = validateRequest(request);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(Map.of("error", validationError));
        }

        Eleve eleve = eleveRepository.findById(userId).orElse(null);
        if (eleve == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Aucun profil élève associé à ce compte."));
        }
        if (eleve.getUtilisateur() != null && !eleve.getUtilisateur().isActif()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Compte désactivé : contactez l'auto-école."));
        }
        if (eleve.getFormation() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Choisissez une formation avant de réserver."));
        }
        // La carte est vérifiée avant toute écriture : un paiement invalide ne crée pas de réservation.
        PaiementSeanceService.CarteBancaire carte = request.paiement == null ? null
                : new PaiementSeanceService.CarteBancaire(
                        request.paiement.titulaire, request.paiement.numero,
                        request.paiement.expiration, request.paiement.cvv);
        paiementSeanceService.validerCarte(carte);

        LocalDateTime start = LocalDateTime.of(request.date, request.time);
        LocalDateTime end = start.plusMinutes(parseDuration(request.duration));
        if (hasOverlap(reservationRepository.findByEleveId(userId), start, end, null)) {
            return conflict("Vous avez déjà une réservation à cet horaire.");
        }

        Moniteur monitor = findAvailableMonitor(eleve, start, end, null);
        if (monitor == null) {
            return conflict("Aucun moniteur disponible pour cette formation à cet horaire.");
        }

        Reservation reservation = new Reservation();
        reservation.setEleve(eleve);
        reservation.setMoniteur(monitor);
        reservation.setDateReservation(start);
        reservation.setDureeMinutes(parseDuration(request.duration));
        reservation.setAdresseDepart(request.place);
        reservation.setNoteClient(request.note);
        reservation.setCodeValidation(generateValidationCode());
        reservation.setStatut(StatutReservation.reservee);

        Reservation saved = reservationRepository.saveAndFlush(reservation);
        // Prix calculé côté serveur + paiement initial (passerelle active ; refus => rollback de la réservation)
        Paiement paiement = paiementSeanceService.payerReservation(saved, carte);
        Map<String, Object> response = toResponse(saved);
        if (paiement != null) {
            Map<String, Object> recu = new HashMap<>();
            recu.put("montant", paiement.getMontant());
            recu.put("statut", paiement.getStatut().name());
            recu.put("reference", paiement.getReference());
            recu.put("carte", "**** " + carte.derniersChiffres());
            recu.put("simule", Boolean.TRUE.equals(paiement.getSimule()));
            response.put("paiement", recu);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** Prix d'une séance pour une durée donnée (affiché avant le paiement, calculé côté serveur). */
    @GetMapping("/tarif")
    public ResponseEntity<?> getTarif(@RequestParam(defaultValue = "1h") String duration) {
        Integer minutes = parseDuration(duration);
        if (minutes == null || minutes <= 0 || minutes > 480) {
            return ResponseEntity.badRequest().body(Map.of("error", "Durée invalide."));
        }
        return ResponseEntity.ok(Map.of(
                "duree_minutes", minutes,
                "montant", paiementSeanceService.calculerPrix(minutes)));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getBooking(
            @PathVariable Integer id) {
        Integer userId = currentUserService.currentUserId();
        if (userId == null) {
            return unauthorized();
        }

        Reservation reservation = reservationRepository.findById(id).orElse(null);
        if (reservation == null) {
            return ResponseEntity.notFound().build();
        }
        if (!reservation.getEleve().getId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Vous ne pouvez pas consulter cette réservation."));
        }
        return ResponseEntity.ok(toResponse(reservation));
    }

    @GetMapping(value = "/{id}/voucher", produces = MediaType.APPLICATION_PDF_VALUE)
    @Transactional(readOnly = true)
    public ResponseEntity<?> downloadVoucher(
            @PathVariable Integer id) {
        Integer userId = currentUserService.currentUserId();
        if (userId == null) {
            return unauthorized();
        }
        Reservation reservation = reservationRepository.findById(id).orElse(null);
        if (reservation == null) {
            return ResponseEntity.notFound().build();
        }
        if (!reservation.getEleve().getId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Vous ne pouvez pas telecharger ce voucher."));
        }

        byte[] pdf = voucherPdfService.generate(reservation);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"voucher-EDUCAR-" + id + ".pdf\"")
                .body(pdf);
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<?> updateBooking(
            @PathVariable Integer id,
            @RequestBody CreateBookingRequest request) {
        Integer userId = currentUserService.currentUserId();
        if (userId == null) {
            return unauthorized();
        }

        Reservation reservation = reservationRepository.findById(id).orElse(null);
        if (reservation == null) {
            return ResponseEntity.notFound().build();
        }
        if (!reservation.getEleve().getId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Vous ne pouvez pas modifier cette réservation."));
        }
        if (reservation.getStatut() != StatutReservation.reservee) {
            return conflict("Cette réservation est annulée ou clôturée : elle ne peut plus être modifiée.");
        }
        Duration delai = Duration.between(LocalDateTime.now(clock), reservation.getDateReservation());
        if (!politiqueAnnulation.modificationAutorisee(delai)) {
            return conflict("Une séance ne peut être modifiée que plus de "
                    + politiqueAnnulation.seuilModificationHeures() + " h avant son début.");
        }

        String validationError = validateRequest(request);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(Map.of("error", validationError));
        }
        if (reservation.getPrixSeance() != null
                && !parseDuration(request.duration).equals(reservation.getDureeMinutes())) {
            return conflict("La durée d'une séance payée ne peut pas être modifiée : "
                    + "annulez-la puis réservez une nouvelle séance.");
        }
        Eleve eleve = reservation.getEleve();
        if (eleve.getFormation() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Choisissez une formation avant de réserver."));
        }

        LocalDateTime start = LocalDateTime.of(request.date, request.time);
        LocalDateTime end = start.plusMinutes(parseDuration(request.duration));
        if (hasOverlap(reservationRepository.findByEleveId(userId), start, end, id)) {
            return conflict("Vous avez déjà une réservation à cet horaire.");
        }

        Moniteur monitor = findAvailableMonitor(eleve, start, end, id);
        if (monitor == null) {
            return conflict("Aucun moniteur disponible pour cette formation à cet horaire.");
        }

        reservation.setMoniteur(monitor);
        reservation.setDateReservation(start);
        reservation.setDureeMinutes(parseDuration(request.duration));
        reservation.setAdresseDepart(request.place);
        reservation.setNoteClient(request.note);
        return ResponseEntity.ok(toResponse(reservationRepository.saveAndFlush(reservation)));
    }

    /**
     * Ancienne route d'annulation du candidat : la réservation n'est plus supprimée
     * (traçabilité financière), elle suit les règles d'annulation candidat
     * (calcul du remboursement côté serveur). Non transactionnelle : voir GestionAnnulationService.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBooking(
            @PathVariable Integer id) {
        Utilisateur utilisateur = currentUserService.requireUser();
        return ResponseEntity.ok(gestionAnnulationService.annulerParCandidat(utilisateur, id));
    }

    private String validateRequest(CreateBookingRequest request) {
        if (request == null || request.date == null || request.time == null) {
            return "Date et heure obligatoires.";
        }
        Integer duration = parseDuration(request.duration);
        if (duration == null || duration <= 0 || duration > 480) {
            return "Durée invalide.";
        }
        return null;
    }

    private String generateValidationCode() {
        return String.format("%06d", VALIDATION_CODE_RANDOM.nextInt(1_000_000));
    }

    private Integer parseDuration(String duration) {
        if (duration == null || duration.isBlank()) {
            return null;
        }

        String value = duration.trim().toLowerCase(Locale.ROOT);
        try {
            if (value.endsWith("h")) {
                return Integer.parseInt(value.substring(0, value.length() - 1).trim()) * 60;
            }
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Moniteur findAvailableMonitor(
            Eleve eleve,
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd,
            Integer ignoredReservationId) {
        // Le moniteur attitré du candidat (premier moniteur de sa formation, celui affiché sur
        // son tableau de bord) est prioritaire ; s'il est pris, un autre moniteur actif et
        // libre de la même formation assure la séance.
        return moniteurRepository.findWithUserByFormationId(eleve.getFormation().getId())
                .stream()
                .filter(monitor -> monitor.getUtilisateur() == null || monitor.getUtilisateur().isActif())
                .filter(monitor -> !hasOverlap(
                        reservationRepository.findByMoniteurIdOrderByDateReservation(monitor.getId()),
                        requestedStart,
                        requestedEnd,
                        ignoredReservationId))
                .findFirst()
                .orElse(null);
    }

    private boolean hasOverlap(
            List<Reservation> reservations,
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd,
            Integer ignoredReservationId) {
        return reservations.stream()
                .filter(reservation -> ignoredReservationId == null
                        || !ignoredReservationId.equals(reservation.getId()))
                .filter(reservation -> reservation.getStatut() == null
                        || !reservation.getStatut().libereCreneau())
                .anyMatch(reservation -> {
                    LocalDateTime existingStart = reservation.getDateReservation();
                    if (existingStart == null) {
                        return false;
                    }
                    LocalDateTime existingEnd = existingStart
                            .plusMinutes(reservation.getDureeMinutes());
                    return requestedStart.isBefore(existingEnd)
                            && requestedEnd.isAfter(existingStart);
                });
    }

    private ResponseEntity<Map<String, String>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Session invalide. Veuillez vous reconnecter."));
    }

    private ResponseEntity<Map<String, String>> conflict(String message) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", message));
    }

    private Map<String, Object> toSlotResponse(
            ReservationRepository.BookingSlotView booking) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", booking.getId());
        LocalDateTime dateReservation = booking.getDateReservation();
        response.put("date_lecon", dateReservation);
        response.put("date", dateReservation == null
                ? null
                : dateReservation.toLocalDate().toString());
        response.put("time", dateReservation == null
                ? null
                : dateReservation.toLocalTime().toString());
        response.put("duree_minutes", booking.getDureeMinutes());
        response.put("statut", booking.getStatut() == null
                ? null
                : booking.getStatut().name());
        // Chaque moniteur a ses propres créneaux : le client filtre sur son moniteur.
        response.put("moniteur_id", booking.getMoniteurId());
        response.put("eleve_id", booking.getEleveId());
        return response;
    }

    private Map<String, Object> toResponse(Reservation reservation) {
        Map<String, Object> response = new HashMap<>();
        LocalDateTime dateReservation = reservation.getDateReservation();
        response.put("id", reservation.getId());
        response.put("date_lecon", dateReservation);
        response.put("date", dateReservation == null
                ? null
                : dateReservation.toLocalDate().toString());
        response.put("time", dateReservation == null
                ? null
                : dateReservation.toLocalTime().toString());
        response.put("duree_minutes", reservation.getDureeMinutes());
        response.put("statut", reservation.getStatut() == null
                ? null
                : reservation.getStatut().name());
        response.put("adresse_depart", reservation.getAdresseDepart());
        response.put("note", reservation.getNoteClient());
        response.put("prix_seance", reservation.getPrixSeance());
        response.put("date_validation", reservation.getDateValidation());
        response.put("mode_validation", reservation.getModeValidation());

        Moniteur monitor = reservation.getMoniteur();
        if (monitor != null) {
            Utilisateur utilisateur = monitor.getUtilisateur();
            response.put("moniteur_id", monitor.getId());
            response.put("moniteur_nom", utilisateur == null ? null : utilisateur.getNom());
            response.put("moniteur_telephone",
                    utilisateur == null ? null : utilisateur.getTelephone());
        }
        return response;
    }

    private Map<String, Object> toMonitorResponse(Reservation reservation) {
        Map<String, Object> response = toResponse(reservation);
        Eleve eleve = reservation.getEleve();
        Utilisateur candidat = eleve == null ? null : eleve.getUtilisateur();
        response.put("eleve_id", eleve == null ? null : eleve.getId());
        response.put("eleve_nom", candidat == null ? null : candidat.getNom());
        response.put("eleve_email", candidat == null ? null : candidat.getEmail());
        response.put("eleve_telephone", candidat == null ? null : candidat.getTelephone());
        response.put("formation_nom", eleve == null || eleve.getFormation() == null
                ? null : eleve.getFormation().getNom());
        return response;
    }

    public static class CreateBookingRequest {
        public LocalDate date;
        public LocalTime time;
        public String duration;
        public String place;
        public String note;
        /** Carte saisie dans la fenêtre de paiement (obligatoire à la création). */
        public CartePaiementRequest paiement;
    }

    public static class CartePaiementRequest {
        public String titulaire;
        public String numero;
        public String expiration;
        public String cvv;
    }
}
