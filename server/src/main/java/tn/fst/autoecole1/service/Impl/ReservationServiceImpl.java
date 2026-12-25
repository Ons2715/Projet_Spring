package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.CreneauDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCandidatDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCreeDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationMoniteurDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationRequest;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.TarifDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ValidationRequest;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.ReservationMapper;
import tn.fst.autoecole1.repository.AnnulationRepository;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.MoniteurRepository;
import tn.fst.autoecole1.repository.ReservationRepository;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Réservation des séances de conduite par le candidat connecté, et planning du moniteur. */
@Service
public class ReservationServiceImpl implements ReservationService {

    private static final SecureRandom CODE_RANDOM = new SecureRandom();
    private static final int DUREE_MAX_MINUTES = 480;

    private final ReservationRepository reservationRepository;
    private final EleveRepository eleveRepository;
    private final MoniteurRepository moniteurRepository;
    private final AnnulationRepository annulationRepository;
    private final VoucherPdfService voucherPdfService;
    private final PaiementSeanceService paiementSeanceService;
    private final SeanceValidationService seanceValidationService;
    private final PolitiqueAnnulation politiqueAnnulation;
    private final CurrentUserService currentUser;
    private final Clock clock;
    private final ReservationMapper mapper;

    public ReservationServiceImpl(ReservationRepository reservationRepository,
                              EleveRepository eleveRepository,
                              MoniteurRepository moniteurRepository,
                              AnnulationRepository annulationRepository,
                              VoucherPdfService voucherPdfService,
                              PaiementSeanceService paiementSeanceService,
                              SeanceValidationService seanceValidationService,
                              PolitiqueAnnulation politiqueAnnulation,
                              CurrentUserService currentUser,
                              Clock clock,
                              ReservationMapper mapper) {
        this.reservationRepository = reservationRepository;
        this.eleveRepository = eleveRepository;
        this.moniteurRepository = moniteurRepository;
        this.annulationRepository = annulationRepository;
        this.voucherPdfService = voucherPdfService;
        this.paiementSeanceService = paiementSeanceService;
        this.seanceValidationService = seanceValidationService;
        this.politiqueAnnulation = politiqueAnnulation;
        this.currentUser = currentUser;
        this.clock = clock;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------------ Consultation

    /** Vérifie que l'utilisateur est connecté, puis renvoie les créneaux réservés. */
    @Transactional(readOnly = true)
    @Override
    public List<CreneauDto> creneauxReserves() {
        currentUser.requireUser();
        return reservationRepository.findAllBookingSlots().stream().map(mapper::toCreneau).toList();
    }

    /** Réservations du candidat par date, avec la date d'annulation de celles qui ont été annulées. */
    @Transactional(readOnly = true)
    @Override
    public List<ReservationCandidatDto> mesReservations() {
        Integer candidatId = currentUser.requireUser().getId();
        // Date d'annulation de chaque séance annulée, pour l'afficher dans l'historique du candidat.
        Map<Integer, LocalDateTime> datesAnnulation = annulationRepository.findByEleveId(candidatId).stream()
                .filter(annulation -> annulation.getDateAnnulation() != null)
                .collect(Collectors.toMap(
                        annulation -> annulation.getReservation().getId(),
                        Annulation::getDateAnnulation,
                        (premiere, seconde) -> premiere));
        return reservationRepository.findByEleveIdOrderByDateReservation(candidatId).stream()
                .map(r -> mapper.toCandidat(r, datesAnnulation.get(r.getId())))
                .toList();
    }

    /** Vérifie le rôle moniteur, puis renvoie ses séances par date. */
    @Transactional(readOnly = true)
    @Override
    public List<ReservationMoniteurDto> planningMoniteur() {
        Integer moniteurId = currentUser.requireRole(Role.moniteur).getId();
        return reservationRepository.findByMoniteurIdOrderByDateReservation(moniteurId).stream()
                .map(mapper::toMoniteur)
                .toList();
    }

    /** Vérifie que la réservation appartient à l'utilisateur connecté, puis la renvoie. */
    @Transactional(readOnly = true)
    @Override
    public ReservationDto detail(Integer id) {
        return mapper.toDto(maReservation(id, "Vous ne pouvez pas consulter cette réservation."));
    }

    /** Vérifie que la réservation appartient à l'utilisateur connecté, puis génère son voucher PDF. */
    @Transactional(readOnly = true)
    @Override
    public byte[] voucher(Integer id) {
        return voucherPdfService.generate(maReservation(id, "Vous ne pouvez pas télécharger ce voucher."));
    }

    /** Prix d'une séance pour une durée donnée (affiché avant le paiement, calculé côté serveur). */
    @Override
    public TarifDto tarif(String duree) {
        int minutes = lireDuree(duree);
        return new TarifDto(minutes, paiementSeanceService.calculerPrix(minutes));
    }

    // ------------------------------------------------------------------ Réservation

    /**
     * Vérifie la demande et la carte, choisit un moniteur libre, enregistre la réservation avec son code de
     * validation, puis encaisse. Si le paiement est refusé, la réservation est annulée avec la transaction.
     */
    @Transactional
    @Override
    public ReservationCreeDto reserver(ReservationRequest request) {
        Integer candidatId = currentUser.requireUser().getId();
        int duree = verifier(request);
        Eleve eleve = eleveRepository.findById(candidatId).orElseThrow(() -> new BusinessException(
                "Aucun profil élève associé à ce compte.", HttpStatus.FORBIDDEN));
        exigerFormation(eleve);
        // La carte est vérifiée avant toute écriture : un paiement invalide ne crée pas de réservation.
        PaiementSeanceService.CarteBancaire carte = mapper.toCarte(request.paiement());
        paiementSeanceService.validerCarte(carte);

        LocalDateTime debut = LocalDateTime.of(request.date(), request.time());
        Moniteur moniteur = moniteurLibre(eleve, debut, duree, null);

        Reservation reservation = mapper.nouvelle(request, eleve, moniteur, debut, duree,
                String.format("%06d", CODE_RANDOM.nextInt(1_000_000)));
        reservation = reservationRepository.saveAndFlush(reservation);

        // Prix calculé côté serveur + paiement initial (passerelle active ; refus => rollback de la réservation)
        Paiement paiement = paiementSeanceService.payerReservation(reservation, carte);
        return mapper.toCreee(reservation,
                paiement == null ? null : mapper.toRecu(paiement, carte.derniersChiffres()));
    }

    /**
     * Déplace une séance encore réservée, si le délai le permet et sans changer la durée d'une séance payée. Un
     * moniteur libre est recherché pour le nouvel horaire.
     */
    @Transactional
    @Override
    public ReservationDto modifier(Integer id, ReservationRequest request) {
        Reservation reservation = maReservation(id, "Vous ne pouvez pas modifier cette réservation.");
        if (reservation.getStatut() != StatutReservation.reservee) {
            throw conflit("Cette réservation est annulée ou clôturée : elle ne peut plus être modifiée.");
        }
        Duration delai = Duration.between(LocalDateTime.now(clock), reservation.getDateReservation());
        if (!politiqueAnnulation.modificationAutorisee(delai)) {
            throw conflit("Une séance ne peut être modifiée que plus de "
                    + politiqueAnnulation.seuilModificationHeures() + " h avant son début.");
        }
        int duree = verifier(request);
        if (reservation.getPrixSeance() != null && duree != reservation.getDureeMinutes()) {
            throw conflit("La durée d'une séance payée ne peut pas être modifiée : "
                    + "annulez-la puis réservez une nouvelle séance.");
        }
        exigerFormation(reservation.getEleve());

        LocalDateTime debut = LocalDateTime.of(request.date(), request.time());
        Moniteur moniteur = moniteurLibre(reservation.getEleve(), debut, duree, id);
        mapper.modifier(request, moniteur, debut, duree, reservation);
        return mapper.toDto(reservationRepository.saveAndFlush(reservation));
    }

    /**
     * Présence validée par le moniteur connecté. Non transactionnelle : le moniteur est lu AVANT la
     * transaction de SeanceValidationService, dont le verrou doit précéder toute autre lecture.
     */
    @Override
    public SeanceValidationService.Resultat validerPresence(ValidationRequest request) {
        return seanceValidationService.valider(currentUser.requireRole(Role.moniteur),
                request == null ? null : request.qr(),
                request == null ? null : request.code());
    }

    // ------------------------------------------------------------------ Règles

    /**
     * Charge la réservation et vérifie qu'elle appartient à l'utilisateur connecté, sinon erreur 403 avec
     * messageRefus.
     */
    private Reservation maReservation(Integer id, String messageRefus) {
        Integer candidatId = currentUser.requireUser().getId();
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation introuvable."));
        if (!reservation.getEleve().getId().equals(candidatId)) {
            throw new BusinessException(messageRefus, HttpStatus.FORBIDDEN);
        }
        return reservation;
    }

    /** Vérifie la date et l'heure, et renvoie la durée en minutes. */
    private static int verifier(ReservationRequest request) {
        if (request == null || request.date() == null || request.time() == null) {
            throw invalide("Date et heure obligatoires.");
        }
        return lireDuree(request.duration());
    }

    /** "2h" ou "120" -> 120 minutes. */
    private static int lireDuree(String duree) {
        String valeur = duree == null ? "" : duree.trim().toLowerCase(Locale.ROOT);
        try {
            int minutes = valeur.endsWith("h")
                    ? Math.multiplyExact(Integer.parseInt(valeur.substring(0, valeur.length() - 1).trim()), 60)
                    : Integer.parseInt(valeur);
            if (minutes > 0 && minutes <= DUREE_MAX_MINUTES) {
                return minutes;
            }
        } catch (ArithmeticException | NumberFormatException e) {
            // durée illisible : même erreur qu'une durée hors limites
        }
        throw invalide("Durée invalide.");
    }

    /** Refuse la réservation si l'élève n'a pas encore choisi de formation. */
    private static void exigerFormation(Eleve eleve) {
        if (eleve.getFormation() == null) {
            throw invalide("Choisissez une formation avant de réserver.");
        }
    }

    /**
     * Le moniteur attitré du candidat (premier moniteur de sa formation, celui affiché sur
     * son tableau de bord) est prioritaire ; s'il est pris, un autre moniteur actif et
     * libre de la même formation assure la séance.
     */
    private Moniteur moniteurLibre(Eleve eleve, LocalDateTime debut, int duree, Integer reservationIgnoree) {
        LocalDateTime fin = debut.plusMinutes(duree);
        if (chevauche(reservationRepository.findByEleveId(eleve.getId()), debut, fin, reservationIgnoree)) {
            throw conflit("Vous avez déjà une réservation à cet horaire.");
        }
        return moniteurRepository.findWithUserByFormationId(eleve.getFormation().getId()).stream()
                .filter(m -> m.getUtilisateur() == null || m.getUtilisateur().isActif())
                .filter(m -> !chevauche(reservationRepository.findByMoniteurIdOrderByDateReservation(m.getId()),
                        debut, fin, reservationIgnoree))
                .findFirst()
                .orElseThrow(() -> conflit("Aucun moniteur disponible pour cette formation à cet horaire."));
    }

    /**
     * Vrai si l'horaire demandé recouvre une réservation active de la liste. La réservation en cours de
     * modification (reservationIgnoree) n'est pas comptée.
     */
    private static boolean chevauche(List<Reservation> reservations, LocalDateTime debut, LocalDateTime fin,
                                     Integer reservationIgnoree) {
        return reservations.stream()
                .filter(r -> reservationIgnoree == null || !reservationIgnoree.equals(r.getId()))
                .filter(r -> r.getStatut() == null || !r.getStatut().libereCreneau())
                .filter(r -> r.getDateReservation() != null)
                .anyMatch(r -> debut.isBefore(r.getDateReservation().plusMinutes(r.getDureeMinutes()))
                        && fin.isAfter(r.getDateReservation()));
    }

    /** Erreur 400 (requête invalide) avec ce message. */
    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }

    /** Erreur 409 (action impossible dans l'état actuel) avec ce message. */
    private static BusinessException conflit(String message) {
        return new BusinessException(message, HttpStatus.CONFLICT);
    }
}
