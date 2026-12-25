package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ApercuAnnulation;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.FinanceMapper;
import tn.fst.autoecole1.repository.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Annulations (candidat / moniteur) et absences : statut de la réservation, calcul financier,
 * demande de remboursement, crédit de l'indemnité et notifications, dans une seule transaction.
 */
@Service
public class AnnulationServiceImpl implements AnnulationService {

    private static final int MOTIF_MAX = 1000;
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final ReservationRepository reservationRepository;
    private final AnnulationRepository annulationRepository;
    private final PaiementRepository paiementRepository;
    private final RemboursementRepository remboursementRepository;
    private final PolitiqueAnnulation politique;
    private final PortefeuilleService portefeuilleService;
    private final NotificationService notificationService;
    private final Clock clock;
    private final FinanceMapper mapper;

    public AnnulationServiceImpl(ReservationRepository reservationRepository,
                             AnnulationRepository annulationRepository,
                             PaiementRepository paiementRepository,
                             RemboursementRepository remboursementRepository,
                             PolitiqueAnnulation politique,
                             PortefeuilleService portefeuilleService,
                             NotificationService notificationService,
                             Clock clock,
                             FinanceMapper mapper) {
        this.reservationRepository = reservationRepository;
        this.annulationRepository = annulationRepository;
        this.paiementRepository = paiementRepository;
        this.remboursementRepository = remboursementRepository;
        this.politique = politique;
        this.portefeuilleService = portefeuilleService;
        this.notificationService = notificationService;
        this.clock = clock;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------------ Aperçu candidat

    /**
     * Fait le même calcul que l'annulation réelle, sans rien enregistrer, et indique la raison si la séance
     * n'est pas annulable.
     */
    @Transactional(readOnly = true)
    @Override
    public ApercuAnnulation apercuCandidat(Utilisateur candidat, Integer reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new BusinessException("Réservation introuvable.", HttpStatus.NOT_FOUND));
        verifierCandidat(candidat, reservation);

        LocalDateTime maintenant = LocalDateTime.now(clock);
        Duration delai = Duration.between(maintenant, reservation.getDateReservation());
        String raison = raisonNonAnnulableCandidat(reservation, maintenant);
        Paiement paiement = paiementConfirme(reservation);
        PolitiqueAnnulation.Calcul calcul = politique.annulationCandidat(montantPaye(paiement), delai);

        return new ApercuAnnulation(
                reservation.getId(),
                reservation.getDateReservation(),
                delai.toMinutes(),
                raison == null,
                raison,
                paiement != null,
                calcul.montantSeance(),
                calcul.pourcentageRemboursement(),
                calcul.pourcentageFrais(),
                calcul.montantRemboursement(),
                calcul.fraisAnnulation());
    }

    // ------------------------------------------------------------------ Cas B : candidat

    /**
     * Verrouille la réservation, calcule le remboursement selon le délai, enregistre l'annulation et la demande
     * de remboursement, puis prévient le candidat et le moniteur.
     */
    @Transactional
    @Override
    public Resultat annulerParCandidat(Utilisateur candidat, Integer reservationId) {
        Reservation reservation = verrouiller(reservationId);
        verifierCandidat(candidat, reservation);
        LocalDateTime maintenant = LocalDateTime.now(clock);
        String raison = raisonNonAnnulableCandidat(reservation, maintenant);
        if (raison != null) {
            throw new BusinessException(raison, HttpStatus.CONFLICT);
        }

        Duration delai = Duration.between(maintenant, reservation.getDateReservation());
        Paiement paiement = paiementConfirme(reservation);
        PolitiqueAnnulation.Calcul calcul = politique.annulationCandidat(montantPaye(paiement), delai);

        Annulation annulation = enregistrer(reservation, candidat, AnnulePar.CANDIDAT, TypeAnnulation.ANNULATION,
                null, delai, calcul, maintenant, StatutReservation.ANNULEE_PAR_CANDIDAT);
        Integer remboursementId = demanderRemboursement(annulation, paiement, maintenant);
        // L'indemnité du moniteur n'est créditée qu'après validation par l'administrateur.

        String quand = reservation.getDateReservation().format(FORMAT_DATE);
        notificationService.notifier(candidat, "Séance annulée",
                "Vous avez annulé la séance du " + quand + ". "
                        + (calcul.montantRemboursement().signum() > 0
                        ? "Remboursement de " + calcul.montantRemboursement() + " DT ("
                        + calcul.pourcentageRemboursement() + " %), frais retenus : " + calcul.fraisAnnulation()
                        + " DT. Il sera effectué après validation par l'administrateur."
                        : "Aucun montant à rembourser."),
                reservation.getId());
        notificationService.notifier(reservation.getMoniteur().getUtilisateur(), "Séance annulée par le candidat",
                nomCandidat(reservation) + " a annulé la séance du " + quand + "."
                        + (calcul.indemniteMoniteur().signum() > 0
                        ? " Indemnité de " + calcul.indemniteMoniteur()
                        + " DT en attente de validation par l'administrateur." : ""),
                reservation.getId());
        return new Resultat(annulation.getId(), remboursementId);
    }

    // ------------------------------------------------------------------ Cas A : moniteur

    /**
     * Refusée si la séance a déjà commencé. Crée la demande de remboursement du candidat et le prévient ; le
     * moniteur ne reçoit aucune indemnité.
     */
    @Transactional
    @Override
    public Resultat annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif) {
        String motifNettoye = motifObligatoire(motif);
        Reservation reservation = verrouiller(reservationId);
        verifierMoniteur(moniteur, reservation);
        verifierStatutReserve(reservation);
        LocalDateTime maintenant = LocalDateTime.now(clock);
        if (!maintenant.isBefore(reservation.getDateReservation())) {
            throw new BusinessException("La séance a déjà commencé : signalez une absence si le candidat "
                    + "ne s'est pas présenté.", HttpStatus.CONFLICT);
        }

        Duration delai = Duration.between(maintenant, reservation.getDateReservation());
        Paiement paiement = paiementConfirme(reservation);
        PolitiqueAnnulation.Calcul calcul = politique.annulationMoniteur(montantPaye(paiement));

        Annulation annulation = enregistrer(reservation, moniteur, AnnulePar.MONITEUR, TypeAnnulation.ANNULATION,
                motifNettoye, delai, calcul, maintenant, StatutReservation.ANNULEE_PAR_MONITEUR);
        Integer remboursementId = demanderRemboursement(annulation, paiement, maintenant);
        // Aucune indemnité pour le moniteur (calcul.indemniteMoniteur() == 0)

        notificationService.notifier(reservation.getEleve().getUtilisateur(), "Séance annulée par votre moniteur",
                "Votre moniteur a annulé la séance du " + reservation.getDateReservation().format(FORMAT_DATE)
                        + ". Motif : " + motifNettoye + ". "
                        + (calcul.montantRemboursement().signum() > 0
                        ? "Vous serez remboursé de " + calcul.montantRemboursement() + " DT ("
                        + calcul.pourcentageRemboursement() + " %)."
                        : "Aucun paiement n'était associé à cette séance.")
                        + " Vous pouvez réserver un nouveau créneau.",
                reservation.getId());
        return new Resultat(annulation.getId(), remboursementId);
    }

    // ------------------------------------------------------------------ Cas C : absence

    /**
     * Possible seulement après l'heure prévue. Le candidat n'est pas remboursé ; l'indemnité du moniteur attend
     * la validation de l'administrateur.
     */
    @Transactional
    @Override
    public Resultat signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire) {
        Reservation reservation = verrouiller(reservationId);
        verifierMoniteur(moniteur, reservation);
        verifierStatutReserve(reservation);
        LocalDateTime maintenant = LocalDateTime.now(clock);
        if (maintenant.isBefore(reservation.getDateReservation())) {
            throw new BusinessException("Une absence ne peut être signalée qu'après l'heure prévue de la séance.",
                    HttpStatus.CONFLICT);
        }
        String motif = commentaire == null || commentaire.isBlank() ? null : limiter(commentaire.trim());

        Duration delai = Duration.between(maintenant, reservation.getDateReservation());
        Paiement paiement = paiementConfirme(reservation);
        PolitiqueAnnulation.Calcul calcul = politique.absence(montantPaye(paiement));

        Annulation annulation = enregistrer(reservation, moniteur, AnnulePar.MONITEUR, TypeAnnulation.ABSENCE,
                motif, delai, calcul, maintenant, StatutReservation.ABSENT);
        // L'indemnité d'absence n'est créditée qu'après validation par l'administrateur.

        notificationService.notifier(reservation.getEleve().getUtilisateur(), "Absence signalée",
                "Votre moniteur a signalé votre absence à la séance du "
                        + reservation.getDateReservation().format(FORMAT_DATE)
                        + ". Conformément aux règles, aucun remboursement n'est accordé.",
                reservation.getId());
        return new Resultat(annulation.getId(), null);
    }

    // ------------------------------------------------------------------ Validation par l'administrateur

    /** L'administrateur valide l'indemnité du moniteur : elle est alors créditée sur son portefeuille. */
    @Transactional
    @Override
    public AnnulationDto validerIndemnite(Utilisateur admin, Integer annulationId) {
        Annulation annulation = annulationRepository.findById(annulationId)
                .orElseThrow(() -> new BusinessException("Annulation introuvable.", HttpStatus.NOT_FOUND));
        if (annulation.getIndemniteMoniteur() == null || annulation.getIndemniteMoniteur().signum() <= 0) {
            throw new BusinessException("Aucune indemnité à valider pour cette annulation.", HttpStatus.CONFLICT);
        }
        if (annulation.isIndemniteValidee()) {
            throw new BusinessException("Cette indemnité est déjà validée.", HttpStatus.CONFLICT);
        }
        // Verrou du portefeuille + garde "déjà créditée" dans crediterIndemnite : jamais de double crédit.
        portefeuilleService.crediterIndemnite(annulation);
        annulation.setIndemniteValidee(true);

        Reservation reservation = annulation.getReservation();
        notificationService.notifier(reservation.getMoniteur().getUtilisateur(), "Indemnité validée",
                "L'administrateur a validé votre indemnité de " + annulation.getIndemniteMoniteur()
                        + " DT pour la séance du " + reservation.getDateReservation().format(FORMAT_DATE)
                        + " : elle est créditée sur votre portefeuille.",
                reservation.getId());
        return mapper.toDto(annulation, remboursementRepository.findByAnnulationId(annulationId).orElse(null));
    }

    // ------------------------------------------------------------------ Consultation

    /** Charge l'annulation et son remboursement éventuel, ou lève une erreur 404. */
    @Transactional(readOnly = true)
    @Override
    public AnnulationDto detail(Integer annulationId) {
        Annulation annulation = annulationRepository.findById(annulationId)
                .orElseThrow(() -> new BusinessException("Annulation introuvable.", HttpStatus.NOT_FOUND));
        return mapper.toDto(annulation, remboursementRepository.findByAnnulationId(annulationId).orElse(null));
    }

    /** Toutes les annulations, chacune avec son remboursement éventuel. */
    @Transactional(readOnly = true)
    @Override
    public List<AnnulationDto> toutes() {
        return annulationRepository.findAllDetaillees().stream()
                .map(a -> mapper.toDto(a, remboursementRepository.findByAnnulationId(a.getId()).orElse(null)))
                .toList();
    }

    /** Annulations des séances du candidat, chacune avec son remboursement éventuel. */
    @Transactional(readOnly = true)
    @Override
    public List<AnnulationDto> duCandidat(Integer eleveId) {
        return annulationRepository.findByEleveId(eleveId).stream()
                .map(a -> mapper.toDto(a, remboursementRepository.findByAnnulationId(a.getId()).orElse(null)))
                .toList();
    }

    /** Annulations des séances du moniteur, chacune avec son remboursement éventuel. */
    @Transactional(readOnly = true)
    @Override
    public List<AnnulationDto> duMoniteur(Integer moniteurId) {
        return annulationRepository.findByMoniteurId(moniteurId).stream()
                .map(a -> mapper.toDto(a, remboursementRepository.findByAnnulationId(a.getId()).orElse(null)))
                .toList();
    }

    // ------------------------------------------------------------------ Interne

    /**
     * Partie commune aux trois cas : enregistre l'annulation avec ses montants, change le statut de la
     * réservation et annule la séance liée. Une réservation ne peut être annulée qu'une fois.
     */
    private Annulation enregistrer(Reservation reservation, Utilisateur auteur, AnnulePar annulePar,
                                   TypeAnnulation type, String motif, Duration delai,
                                   PolitiqueAnnulation.Calcul calcul, LocalDateTime maintenant,
                                   StatutReservation nouveauStatut) {
        if (annulationRepository.existsByReservationId(reservation.getId())) {
            throw new BusinessException("Cette réservation a déjà été annulée.", HttpStatus.CONFLICT);
        }
        Annulation annulation = new Annulation();
        annulation.setReservation(reservation);
        annulation.setAuteur(auteur);
        annulation.setAnnulePar(annulePar);
        annulation.setType(type);
        annulation.setMotif(motif);
        annulation.setDateAnnulation(maintenant);
        annulation.setDelaiMinutes(delai.toMinutes());
        annulation.setMontantSeance(calcul.montantSeance());
        annulation.setPourcentageRemboursement(calcul.pourcentageRemboursement());
        annulation.setMontantRemboursement(calcul.montantRemboursement());
        annulation.setFraisAnnulation(calcul.fraisAnnulation());
        annulation.setIndemniteMoniteur(calcul.indemniteMoniteur());
        annulation = annulationRepository.saveAndFlush(annulation);

        reservation.setStatut(nouveauStatut);
        Seance seance = reservation.getSeance();
        if (seance != null) {
            seance.setStatut(StatutSeance.annulee);
        }
        return annulation;
    }

    /**
     * Crée un remboursement EN_ATTENTE et renvoie son id, ou null s'il n'y a rien à rembourser. Le total
     * remboursé ne peut pas dépasser le montant payé.
     */
    private Integer demanderRemboursement(Annulation annulation, Paiement paiement, LocalDateTime maintenant) {
        BigDecimal montant = annulation.getMontantRemboursement();
        if (paiement == null || montant.signum() <= 0) {
            return null;
        }
        BigDecimal dejaEngage = remboursementRepository
                .sumByPaiementIdAndStatutNot(paiement.getId(), StatutRemboursement.ECHEC);
        if (dejaEngage.add(montant).compareTo(paiement.getMontant()) > 0) {
            throw new BusinessException("Le montant remboursé dépasserait le montant payé.", HttpStatus.CONFLICT);
        }
        Remboursement remboursement = new Remboursement();
        remboursement.setPaiement(paiement);
        remboursement.setAnnulation(annulation);
        remboursement.setMontant(montant);
        remboursement.setStatut(StatutRemboursement.EN_ATTENTE);
        remboursement.setDateDemande(maintenant);
        remboursement.setTentatives(0);
        return remboursementRepository.save(remboursement).getId();
    }

    /** Charge la réservation en la verrouillant, pour empêcher deux annulations simultanées. */
    private Reservation verrouiller(Integer reservationId) {
        return reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new BusinessException("Réservation introuvable.", HttpStatus.NOT_FOUND));
    }

    /** Seul un paiement confirmé (valide) donne lieu à remboursement / indemnité. */
    private Paiement paiementConfirme(Reservation reservation) {
        return paiementRepository.findByReservationId(reservation.getId())
                .filter(p -> p.getStatut() == StatutPaiement.valide)
                .orElse(null);
    }

    /** Montant du paiement, ou 0 s'il n'y a pas de paiement confirmé. */
    private static BigDecimal montantPaye(Paiement paiement) {
        return paiement == null ? BigDecimal.ZERO : paiement.getMontant();
    }

    /** Vérifie que la réservation appartient bien à ce candidat, sinon erreur 403. */
    private void verifierCandidat(Utilisateur candidat, Reservation reservation) {
        if (candidat.getRole() != Role.eleve || reservation.getEleve() == null
                || !reservation.getEleve().getId().equals(candidat.getId())) {
            throw new BusinessException("Vous ne pouvez annuler que vos propres réservations.", HttpStatus.FORBIDDEN);
        }
    }

    /** Vérifie que la séance est bien attribuée à ce moniteur, sinon erreur 403. */
    private void verifierMoniteur(Utilisateur moniteur, Reservation reservation) {
        if (moniteur.getRole() != Role.moniteur || reservation.getMoniteur() == null
                || !reservation.getMoniteur().getId().equals(moniteur.getId())) {
            throw new BusinessException("Cette séance ne vous est pas attribuée.", HttpStatus.FORBIDDEN);
        }
    }

    /** Vérifie que la réservation est encore active : ni terminée, ni déjà annulée. */
    private void verifierStatutReserve(Reservation reservation) {
        if (reservation.getStatut() != StatutReservation.reservee
                || annulationRepository.existsByReservationId(reservation.getId())) {
            throw new BusinessException(reservation.getStatut() == StatutReservation.terminee
                    ? "Cette séance est déjà terminée."
                    : "Cette réservation a déjà été annulée ou clôturée.", HttpStatus.CONFLICT);
        }
    }

    /** Raison pour laquelle le candidat ne peut pas annuler, ou null si l'annulation est possible. */
    private String raisonNonAnnulableCandidat(Reservation reservation, LocalDateTime maintenant) {
        if (reservation.getStatut() != StatutReservation.reservee
                || annulationRepository.existsByReservationId(reservation.getId())) {
            return reservation.getStatut() == StatutReservation.terminee
                    ? "Cette séance est déjà terminée."
                    : "Cette réservation a déjà été annulée ou clôturée.";
        }
        if (!maintenant.isBefore(reservation.getDateReservation())) {
            return "Seules les séances à venir peuvent être annulées.";
        }
        return null;
    }

    /** Vérifie que le motif est présent et le renvoie sans espaces autour. */
    private static String motifObligatoire(String motif) {
        if (motif == null || motif.isBlank()) {
            throw new BusinessException("Le motif de l'annulation est obligatoire.", HttpStatus.BAD_REQUEST);
        }
        return limiter(motif.trim());
    }

    /** Refuse un texte plus long que la limite autorisée. */
    private static String limiter(String texte) {
        if (texte.length() > MOTIF_MAX) {
            throw new BusinessException("Le motif ne peut pas dépasser " + MOTIF_MAX + " caractères.",
                    HttpStatus.BAD_REQUEST);
        }
        return texte;
    }

    /** Nom du candidat pour les notifications, ou « Le candidat » s'il est inconnu. */
    private static String nomCandidat(Reservation reservation) {
        Eleve eleve = reservation.getEleve();
        return eleve == null || eleve.getUtilisateur() == null ? "Le candidat" : eleve.getUtilisateur().getNom();
    }
}
