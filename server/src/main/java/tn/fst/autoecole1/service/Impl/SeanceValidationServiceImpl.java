package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Enum.StatutSeance;
import tn.fst.autoecole1.config.ValidationSeanceProperties;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.ReservationRepository;
import tn.fst.autoecole1.repository.SeanceRepository;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validation de la présence du candidat par le moniteur : scan du QR code du voucher
 * ou saisie du code de validation à 6 chiffres. La séance passe à "terminee".
 */
@Service
public class SeanceValidationServiceImpl implements SeanceValidationService {

    /** Format du QR code du voucher : "EduCar validation=<code>;reservation=<id>". */
    private static final Pattern QR_PATTERN =
            Pattern.compile("validation=([A-Za-z0-9-]+);reservation=(\\d+)");
    private static final Pattern CODE_PATTERN = Pattern.compile("\\d{6}");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final ReservationRepository reservationRepository;
    private final SeanceRepository seanceRepository;
    private final NotificationService notificationService;
    private final ValidationSeanceProperties properties;
    private final Clock clock;
    private final Map<Integer, Deque<Instant>> echecs = new ConcurrentHashMap<>();

    public SeanceValidationServiceImpl(ReservationRepository reservationRepository,
                                       SeanceRepository seanceRepository,
                                       NotificationService notificationService,
                                       ValidationSeanceProperties properties,
                                       Clock clock) {
        this.reservationRepository = reservationRepository;
        this.seanceRepository = seanceRepository;
        this.notificationService = notificationService;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Retrouve la réservation par QR code ou par code, vérifie son moniteur, son statut et l'horaire, puis
     * termine la séance, ajoute 1 h au compteur du candidat et le prévient.
     */
    @Transactional
    @Override
    public Resultat valider(Utilisateur moniteur, String contenuQr, String codeSaisi) {
        if (moniteur.getRole() != Role.moniteur) {
            throw new BusinessException("Accès réservé aux moniteurs.", HttpStatus.FORBIDDEN);
        }
        verifierLimite(moniteur.getId());

        boolean parQr = contenuQr != null && !contenuQr.isBlank();
        Reservation reservation;
        if (parQr) {
            Matcher m = QR_PATTERN.matcher(contenuQr.trim());
            if (!m.find()) {
                throw echec(moniteur, "Ce QR code n'est pas un voucher EduCar.", HttpStatus.BAD_REQUEST);
            }
            Integer reservationId = Integer.valueOf(m.group(2));
            reservation = reservationRepository.findByIdForUpdate(reservationId)
                    .orElseThrow(() -> echec(moniteur, "Voucher inconnu.", HttpStatus.NOT_FOUND));
            if (!appartientA(reservation, moniteur)) {
                throw echec(moniteur, "Ce voucher concerne une séance attribuée à un autre moniteur.",
                        HttpStatus.FORBIDDEN);
            }
            if (!codesEgaux(reservation.getCodeValidation(), m.group(1))) {
                throw echec(moniteur, "QR code invalide ou falsifié.", HttpStatus.BAD_REQUEST);
            }
        } else {
            String code = codeSaisi == null ? "" : codeSaisi.replaceAll("\\s", "");
            if (!CODE_PATTERN.matcher(code).matches()) {
                throw new BusinessException("Le code de validation comporte 6 chiffres.", HttpStatus.BAD_REQUEST);
            }
            reservation = trouverParCode(moniteur, code);
        }

        verifierStatut(reservation);
        verifierFenetre(reservation);

        LocalDateTime maintenant = LocalDateTime.now(clock);
        reservation.setStatut(StatutReservation.terminee);
        reservation.setDateValidation(maintenant);
        reservation.setModeValidation(parQr ? "QR" : "CODE");

        Eleve eleve = reservation.getEleve();
        // Compteur d'heures : 0 à l'inscription, +1 par séance effectuée (validée par le moniteur).
        BigDecimal heures = BigDecimal.ONE;
        eleve.setHeuresEffectuees(eleve.getHeuresEffectuees().add(heures));

        Seance seance = reservation.getSeance();
        if (seance == null) {
            seance = new Seance();
            seance.setEleve(eleve);
            seance.setMoniteur(reservation.getMoniteur());
            seance.setDateLecon(reservation.getDateReservation());
            seance.setDureeMinutes(reservation.getDureeMinutes());
            seance.setAdresseDepart(reservation.getAdresseDepart());
            seance = seanceRepository.save(seance);
            reservation.setSeance(seance);
        }
        seance.setStatut(StatutSeance.terminee);

        echecs.remove(moniteur.getId());
        notificationService.notifier(eleve.getUtilisateur(), "Séance validée",
                "Votre présence à la séance du " + reservation.getDateReservation().format(FORMAT)
                        + " a été validée par votre moniteur. " + heures + " h ajoutée(s) à vos heures effectuées.",
                reservation.getId());

        Utilisateur u = eleve.getUtilisateur();
        return new Resultat(
                reservation.getId(),
                VoucherPdfServiceImpl.voucherId(reservation.getId()),
                u == null ? null : u.getNom(),
                u == null ? null : u.getTelephone(),
                eleve.getFormation() == null ? null : eleve.getFormation().getNom(),
                reservation.getDateReservation(),
                reservation.getDureeMinutes(),
                reservation.getModeValidation(),
                maintenant,
                eleve.getHeuresEffectuees());
    }

    /**
     * Cherche la séance du moniteur qui a ce code, en priorité parmi celles à valider maintenant. Si plusieurs
     * correspondent, le QR code est exigé.
     */
    private Reservation trouverParCode(Utilisateur moniteur, String code) {
        List<Reservation> candidates = reservationRepository
                .findByMoniteurIdAndCodeValidation(moniteur.getId(), code);
        if (candidates.isEmpty()) {
            throw echec(moniteur, "Aucune de vos séances ne correspond à ce code.", HttpStatus.NOT_FOUND);
        }
        // Priorité aux séances encore à valider, dans la fenêtre horaire.
        List<Reservation> valides = candidates.stream()
                .filter(r -> r.getStatut() == StatutReservation.reservee && dansFenetre(r))
                .toList();
        Reservation choisie = valides.size() == 1 ? valides.get(0)
                : valides.isEmpty() ? candidates.get(0) : null;
        if (choisie == null) {
            throw new BusinessException("Plusieurs séances correspondent à ce code : scannez le QR code du voucher.",
                    HttpStatus.CONFLICT);
        }
        return reservationRepository.findByIdForUpdate(choisie.getId()).orElseThrow();
    }

    /** Refuse une séance déjà validée, annulée ou marquée absente. */
    private void verifierStatut(Reservation reservation) {
        StatutReservation statut = reservation.getStatut();
        if (statut == StatutReservation.terminee) {
            throw new BusinessException("Cette séance a déjà été validée"
                    + (reservation.getDateValidation() == null ? "." : " le " + reservation.getDateValidation().format(FORMAT) + "."),
                    HttpStatus.CONFLICT);
        }
        if (statut == StatutReservation.ABSENT) {
            throw new BusinessException("Une absence a déjà été signalée pour cette séance.", HttpStatus.CONFLICT);
        }
        if (statut != StatutReservation.reservee) {
            throw new BusinessException("Cette séance a été annulée : le voucher n'est plus valable.", HttpStatus.CONFLICT);
        }
    }

    /** Refuse une validation trop tôt ou trop tard par rapport à l'heure de la séance. */
    private void verifierFenetre(Reservation reservation) {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        LocalDateTime debut = reservation.getDateReservation();
        if (maintenant.isBefore(debut.minusMinutes(properties.getAvanceMinutes()))) {
            throw new BusinessException("Trop tôt : la séance du " + debut.format(FORMAT) + " ne peut être validée qu'à partir de "
                    + debut.minusMinutes(properties.getAvanceMinutes()).format(DateTimeFormatter.ofPattern("HH:mm")) + ".",
                    HttpStatus.CONFLICT);
        }
        if (maintenant.isAfter(debut.plusMinutes(properties.getDelaiApresMinutes()))) {
            throw new BusinessException("Le délai de validation de cette séance est dépassé.", HttpStatus.CONFLICT);
        }
    }

    /** Vrai si la séance peut être validée maintenant (même période que verifierFenetre, sans lever d'erreur). */
    private boolean dansFenetre(Reservation r) {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        return !maintenant.isBefore(r.getDateReservation().minusMinutes(properties.getAvanceMinutes()))
                && !maintenant.isAfter(r.getDateReservation().plusMinutes(properties.getDelaiApresMinutes()));
    }

    /** Vrai si la séance est attribuée à ce moniteur. */
    private static boolean appartientA(Reservation reservation, Utilisateur moniteur) {
        return reservation.getMoniteur() != null && reservation.getMoniteur().getId().equals(moniteur.getId());
    }

    /** Compare les deux codes en temps constant, pour ne donner aucun indice à un attaquant. */
    private static boolean codesEgaux(String attendu, String recu) {
        if (attendu == null || recu == null) {
            return false;
        }
        return MessageDigest.isEqual(attendu.getBytes(StandardCharsets.UTF_8), recu.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------ Anti force brute

    /** Bloque le moniteur s'il a fait trop de tentatives invalides récemment (erreur 429). */
    private void verifierLimite(Integer moniteurId) {
        Deque<Instant> liste = echecs.get(moniteurId);
        if (liste == null) {
            return;
        }
        synchronized (liste) {
            purger(liste);
            if (liste.size() >= properties.getMaxEchecs()) {
                throw new BusinessException("Trop de tentatives invalides. Réessayez dans quelques minutes.",
                        HttpStatus.TOO_MANY_REQUESTS);
            }
        }
    }

    /** Compte une tentative invalide pour ce moniteur et renvoie l'erreur à lever. */
    private BusinessException echec(Utilisateur moniteur, String message, HttpStatus status) {
        Deque<Instant> liste = echecs.computeIfAbsent(moniteur.getId(), id -> new ArrayDeque<>());
        synchronized (liste) {
            purger(liste);
            liste.addLast(clock.instant());
        }
        return new BusinessException(message, status);
    }

    /** Retire de la liste les échecs trop anciens pour être comptés. */
    private void purger(Deque<Instant> liste) {
        Instant limite = clock.instant().minusSeconds(properties.getFenetreEchecsMinutes() * 60L);
        while (!liste.isEmpty() && liste.peekFirst().isBefore(limite)) {
            liste.pollFirst();
        }
    }
}