package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.StatutExamen;
import tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen;
import tn.fst.autoecole1.Entity.Enum.TypeExamen;
import tn.fst.autoecole1.Entity.Examen;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.examen.ExamenDtos.InscriptionExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ResultatRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.SessionCodeDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.ExamenMapper;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.ExamenRepository;
import tn.fst.autoecole1.repository.InscriptionExamenRepository;
import tn.fst.autoecole1.repository.InscriptionExamenRepository.PlacesOccupees;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Demandes d'examen du code : demande du candidat, réponse de l'admin ou d'un moniteur, expiration.
 *
 * Ordre des verrous : élève, puis examen, puis inscription. Chaque transaction d'écriture pose son premier
 * verrou avant toute lecture simple : en REPEATABLE READ, les lectures suivantes voient ainsi ce qu'a validé
 * la transaction qui détenait le verrou.
 */
@Service
public class InscriptionExamenServiceImpl implements InscriptionExamenService {

    private static final Duration DELAI_REPONSE = Duration.ofHours(24);
    private static final int TEXTE_MAX = 1000;
    private static final BigDecimal NOTE_MAX = new BigDecimal("999.99");
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");
    private static final Set<StatutInscriptionExamen> RESULTATS = EnumSet.of(
            StatutInscriptionExamen.presente, StatutInscriptionExamen.absente,
            StatutInscriptionExamen.reussie, StatutInscriptionExamen.echouee);

    private final InscriptionExamenRepository inscriptionRepository;
    private final ExamenRepository examenRepository;
    private final EleveRepository eleveRepository;
    private final NotificationService notificationService;
    private final ExamenVoucherPdfService examenVoucherPdfService;
    private final Clock clock;
    private final ExamenMapper mapper;

    public InscriptionExamenServiceImpl(InscriptionExamenRepository inscriptionRepository,
                                    ExamenRepository examenRepository,
                                    EleveRepository eleveRepository,
                                    NotificationService notificationService,
                                    ExamenVoucherPdfService examenVoucherPdfService,
                                    Clock clock,
                                    ExamenMapper mapper) {
        this.inscriptionRepository = inscriptionRepository;
        this.examenRepository = examenRepository;
        this.eleveRepository = eleveRepository;
        this.notificationService = notificationService;
        this.examenVoucherPdfService = examenVoucherPdfService;
        this.clock = clock;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------------ Candidat

    /** Sessions du code programmées et à venir ; le statut du candidat est null s'il n'a rien demandé. */
    @Transactional(readOnly = true)
    @Override
    public List<SessionCodeDto> sessionsCode(Utilisateur candidat) {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        List<Examen> sessions = examenRepository.findByTypeExamenAndStatutAndDateExamenAfterOrderByDateExamen(
                TypeExamen.code, StatutExamen.programme, maintenant);
        Map<Integer, Long> occupees = placesOccupees(sessions);
        Map<Integer, StatutInscriptionExamen> mesStatuts = inscriptionRepository.findByEleveId(candidat.getId())
                .stream().collect(Collectors.toMap(i -> i.getExamen().getId(), i -> statutEffectif(i, maintenant)));
        return sessions.stream()
                .map(e -> new SessionCodeDto(e.getId(), e.getDateExamen(), e.getLieu(), e.getCapacite(),
                        Math.max(0, e.getCapacite() - occupees.getOrDefault(e.getId(), 0L)),
                        mesStatuts.get(e.getId())))
                .toList();
    }

    /** Demandes du candidat, avec leur statut réel au moment de l'appel. */
    @Transactional(readOnly = true)
    @Override
    public List<InscriptionExamenDto> duCandidat(Utilisateur candidat) {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        return inscriptionRepository.findDetailleesDuCandidat(candidat.getId()).stream()
                .map(i -> toDto(i, maintenant)).toList();
    }

    /**
     * Vérifie que la session est ouverte, que le candidat n'a pas déjà une demande ou une inscription bloquante
     * et qu'il reste une place. Une demande expirée pour la même session est réutilisée.
     */
    @Transactional
    @Override
    public InscriptionExamenDto demander(Utilisateur candidat, Integer examenId) {
        if (examenId == null) {
            throw new BusinessException("Veuillez choisir une session d'examen.", HttpStatus.BAD_REQUEST);
        }
        Eleve eleve = eleveRepository.findByIdForUpdate(candidat.getId())
                .orElseThrow(() -> new NotFoundException("Profil candidat introuvable."));
        Examen examen = examenRepository.findByIdForUpdate(examenId)
                .orElseThrow(() -> new NotFoundException("Session d'examen introuvable."));

        LocalDateTime maintenant = LocalDateTime.now(clock);
        // Une demande hors délai ne doit pas bloquer le candidat jusqu'au prochain passage de la tâche planifiée.
        inscriptionRepository.findIdsDemandesDepasseesDuCandidat(eleve.getId(), maintenant).forEach(this::expirer);

        if (examen.getTypeExamen() != TypeExamen.code || examen.getStatut() != StatutExamen.programme
                || !examen.getDateExamen().isAfter(maintenant)) {
            throw conflit("Cette session d'examen n'est pas ouverte aux demandes.");
        }

        InscriptionExamen inscription = null;
        for (InscriptionExamen existante : inscriptionRepository.findDetailleesDuCandidat(eleve.getId())) {
            verifierInscriptionExistante(existante, maintenant);
            if (existante.getExamen().getId().equals(examenId)) {
                inscription = existante;
            }
        }
        if (inscription != null && inscription.getStatut() != StatutInscriptionExamen.expiree) {
            throw conflit(inscription.getStatut() == StatutInscriptionExamen.refusee
                    ? "Votre demande pour cette session a été refusée. Choisissez une autre session."
                    : "Vous avez déjà une inscription pour cette session.");
        }
        if (placesOccupees(List.of(examen)).getOrDefault(examenId, 0L) >= examen.getCapacite()) {
            throw conflit("Cette session est complète. Choisissez une autre session.");
        }

        if (inscription == null) {
            inscription = new InscriptionExamen();
            inscription.setEleve(eleve);
            inscription.setExamen(examen);
        }
        inscription.setStatut(StatutInscriptionExamen.en_attente);
        inscription.setDateDemande(maintenant);
        inscription.setDateLimiteReponse(dateLimite(maintenant, examen));
        inscription.setDateReponse(null);
        inscription.setMotifRefus(null);
        inscription.setReponduParId(null);
        return toDto(inscriptionRepository.saveAndFlush(inscription), maintenant);
    }

    /** Convocation PDF : uniquement pour sa propre inscription confirmée à une session encore programmée. */
    @Transactional(readOnly = true)
    @Override
    public byte[] convocation(Utilisateur candidat, Integer inscriptionId) {
        InscriptionExamen inscription = inscriptionRepository.findById(inscriptionId)
                .orElseThrow(() -> new NotFoundException("Demande d'examen introuvable."));
        if (!inscription.getEleve().getId().equals(candidat.getId())) {
            throw new BusinessException("Vous ne pouvez pas télécharger cette convocation.", HttpStatus.FORBIDDEN);
        }
        if (inscription.getStatut() != StatutInscriptionExamen.inscrite) {
            throw conflit("La convocation est disponible uniquement pour un examen confirmé.");
        }
        if (inscription.getExamen().getStatut() == StatutExamen.annule) {
            throw conflit("Cette session d'examen a été annulée.");
        }
        return examenVoucherPdfService.generate(inscription);
    }

    // ------------------------------------------------------------------ Admin / moniteur

    /** Demandes en attente dont le délai de réponse n'est pas dépassé. */
    @Transactional(readOnly = true)
    @Override
    public List<InscriptionExamenDto> demandesEnAttente() {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        return inscriptionRepository.findDemandesEnAttente(maintenant).stream()
                .map(i -> toDto(i, maintenant)).toList();
    }

    /**
     * Vérifie que la demande attend encore une réponse et que la session est toujours programmée, puis inscrit
     * le candidat et le prévient.
     */
    @Transactional
    @Override
    public InscriptionExamenDto confirmer(Utilisateur auteur, Integer inscriptionId) {
        InscriptionExamen inscription = verrouiller(inscriptionId);
        LocalDateTime maintenant = LocalDateTime.now(clock);
        verifierReponsePossible(inscription, maintenant);
        Examen examen = inscription.getExamen();
        if (examen.getStatut() != StatutExamen.programme || !examen.getDateExamen().isAfter(maintenant)) {
            throw conflit("Cette session d'examen n'est plus programmée : la demande ne peut pas être confirmée.");
        }

        repondre(inscription, auteur, StatutInscriptionExamen.inscrite, null, maintenant);
        notificationService.notifier(inscription.getEleve().getUtilisateur(), "Examen du code confirmé",
                "Votre inscription à l'examen du code du " + examen.getDateExamen().format(FORMAT_DATE)
                        + " (" + examen.getLieu() + ") est confirmée.", null);
        return toDto(inscription, maintenant);
    }

    /**
     * Vérifie le motif et que la demande attend encore une réponse, puis enregistre le refus et prévient le
     * candidat.
     */
    @Transactional
    @Override
    public InscriptionExamenDto refuser(Utilisateur auteur, Integer inscriptionId, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new BusinessException("Le motif du refus est obligatoire.", HttpStatus.BAD_REQUEST);
        }
        String motifNettoye = limiter(motif, "Le motif");
        InscriptionExamen inscription = verrouiller(inscriptionId);
        LocalDateTime maintenant = LocalDateTime.now(clock);
        verifierReponsePossible(inscription, maintenant);

        repondre(inscription, auteur, StatutInscriptionExamen.refusee, motifNettoye, maintenant);
        notificationService.notifier(inscription.getEleve().getUtilisateur(), "Demande d'examen refusée",
                "Votre demande pour l'examen du code du "
                        + inscription.getExamen().getDateExamen().format(FORMAT_DATE)
                        + " a été refusée. Motif : " + motifNettoye
                        + ". Vous pouvez choisir une autre session.", null);
        return toDto(inscription, maintenant);
    }

    /** Présence et résultat, saisis par l'administrateur une fois l'examen commencé. */
    @Transactional
    @Override
    public InscriptionExamenDto enregistrerResultat(Integer inscriptionId, ResultatRequest request) {
        if (request.statut() == null || !RESULTATS.contains(request.statut())) {
            throw new BusinessException("Le résultat doit être presente, absente, reussie ou echouee.",
                    HttpStatus.BAD_REQUEST);
        }
        if (request.note() != null && (request.note().signum() < 0 || request.note().compareTo(NOTE_MAX) > 0)) {
            throw new BusinessException("La note est invalide.", HttpStatus.BAD_REQUEST);
        }
        InscriptionExamen inscription = verrouiller(inscriptionId);
        if (inscription.getStatut() != StatutInscriptionExamen.inscrite
                && !RESULTATS.contains(inscription.getStatut())) {
            throw conflit("Seule une inscription confirmée peut recevoir un résultat.");
        }
        LocalDateTime maintenant = LocalDateTime.now(clock);
        if (maintenant.isBefore(inscription.getExamen().getDateExamen())) {
            throw conflit("Le résultat ne peut être saisi qu'après le début de l'examen.");
        }
        String remarque = request.remarque() == null || request.remarque().isBlank()
                ? null : limiter(request.remarque(), "La remarque");
        mapper.appliquer(new ResultatRequest(request.statut(), request.note(), remarque), inscription);
        return toDto(inscription, maintenant);
    }

    // ------------------------------------------------------------------ Expiration

    /** Lue par la tâche planifiée, qui fait ensuite expirer chaque demande. */
    @Transactional(readOnly = true)
    @Override
    public List<Integer> idsDemandesDepassees() {
        return inscriptionRepository.findIdsDemandesDepassees(LocalDateTime.now(clock));
    }

    /** Fait expirer la demande si elle est toujours en attente et hors délai ; sinon ne fait rien. */
    @Transactional
    @Override
    public boolean expirer(Integer inscriptionId) {
        InscriptionExamen inscription = inscriptionRepository.findByIdForUpdate(inscriptionId).orElse(null);
        if (inscription == null || !delaiDepasse(inscription, LocalDateTime.now(clock))) {
            return false;
        }
        inscription.setStatut(StatutInscriptionExamen.expiree);
        notificationService.notifier(inscription.getEleve().getUtilisateur(), "Demande d'examen expirée",
                "Votre demande pour l'examen du code du "
                        + inscription.getExamen().getDateExamen().format(FORMAT_DATE)
                        + " n'a pas reçu de réponse à temps. Vous pouvez refaire une demande "
                        + "si la session est encore disponible.", null);
        return true;
    }

    // ------------------------------------------------------------------ Utilisé aussi par ExamenService

    /** Nombre de places occupées par id d'examen (absent = aucune). */
    @Transactional(readOnly = true)
    @Override
    public Map<Integer, Long> placesOccupees(List<Examen> examens) {
        if (examens.isEmpty()) {
            return Map.of();
        }
        return inscriptionRepository.compterPlacesOccupees(
                        examens.stream().map(Examen::getId).toList(), LocalDateTime.now(clock))
                .stream().collect(Collectors.toMap(PlacesOccupees::getExamenId, PlacesOccupees::getTotal));
    }

    /** Après un changement de date : la limite reste à 24 h au plus, sans dépasser la nouvelle date. */
    @Transactional
    @Override
    public void recalculerDatesLimites(Examen examen) {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        for (Integer id : inscriptionRepository.findIdsDemandesEnAttente(examen.getId())) {
            InscriptionExamen inscription = inscriptionRepository.findByIdForUpdate(id).orElse(null);
            if (inscription != null && inscription.getStatut() == StatutInscriptionExamen.en_attente
                    && !delaiDepasse(inscription, maintenant)) {
                inscription.setDateLimiteReponse(dateLimite(inscription.getDateDemande(), examen));
            }
        }
    }

    // ------------------------------------------------------------------ Interne

    /**
     * Bloque une nouvelle demande si le candidat a déjà une demande en attente, un examen à venir confirmé ou
     * l'examen du code réussi.
     */
    private static void verifierInscriptionExistante(InscriptionExamen inscription, LocalDateTime maintenant) {
        Examen examen = inscription.getExamen();
        if (examen.getTypeExamen() != TypeExamen.code) {
            return;
        }
        switch (inscription.getStatut()) {
            case en_attente -> throw conflit("Vous avez déjà une demande d'examen du code en attente.");
            case reussie -> throw conflit("Vous avez déjà réussi l'examen du code.");
            case inscrite -> {
                if (examen.getStatut() != StatutExamen.annule && examen.getDateExamen().isAfter(maintenant)) {
                    throw conflit("Vous avez déjà une inscription confirmée à un examen du code à venir.");
                }
            }
            default -> { }
        }
    }

    /** Charge l'inscription en la verrouillant, pour empêcher deux réponses simultanées. */
    private InscriptionExamen verrouiller(Integer id) {
        return inscriptionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Demande d'examen introuvable."));
    }

    /** Vérifie que la demande n'est ni expirée ni déjà traitée. */
    private static void verifierReponsePossible(InscriptionExamen inscription, LocalDateTime maintenant) {
        if (inscription.getStatut() == StatutInscriptionExamen.expiree || delaiDepasse(inscription, maintenant)) {
            throw conflit("Le délai de réponse est dépassé : cette demande a expiré.");
        }
        if (inscription.getStatut() != StatutInscriptionExamen.en_attente) {
            throw conflit("Cette demande a déjà été traitée.");
        }
    }

    /** Enregistre la réponse : nouveau statut, motif éventuel, date et auteur. */
    private static void repondre(InscriptionExamen inscription, Utilisateur auteur, StatutInscriptionExamen statut,
                                 String motif, LocalDateTime maintenant) {
        inscription.setStatut(statut);
        inscription.setMotifRefus(motif);
        inscription.setDateReponse(maintenant);
        inscription.setReponduParId(auteur.getId());
    }

    /** Date limite de réponse : 24 h après la demande, sans dépasser la date de l'examen. */
    private static LocalDateTime dateLimite(LocalDateTime dateDemande, Examen examen) {
        LocalDateTime limite = dateDemande.plus(DELAI_REPONSE);
        return limite.isAfter(examen.getDateExamen()) ? examen.getDateExamen() : limite;
    }

    /** Vrai si la demande est encore en attente alors que sa date limite est passée. */
    private static boolean delaiDepasse(InscriptionExamen inscription, LocalDateTime maintenant) {
        return inscription.getStatut() == StatutInscriptionExamen.en_attente
                && maintenant.isAfter(inscription.getDateLimiteReponse());
    }

    /** Une demande hors délai est présentée comme expirée même si la tâche planifiée n'est pas encore passée. */
    private static StatutInscriptionExamen statutEffectif(InscriptionExamen inscription, LocalDateTime maintenant) {
        return delaiDepasse(inscription, maintenant) ? StatutInscriptionExamen.expiree : inscription.getStatut();
    }

    /** Nettoie le texte et refuse plus de 1000 caractères ; champ est le nom affiché dans l'erreur. */
    private static String limiter(String texte, String champ) {
        String nettoye = texte.trim();
        if (nettoye.length() > TEXTE_MAX) {
            throw new BusinessException(champ + " ne peut pas dépasser " + TEXTE_MAX + " caractères.",
                    HttpStatus.BAD_REQUEST);
        }
        return nettoye;
    }

    /** Erreur 409 (action impossible dans l'état actuel) avec ce message. */
    private static BusinessException conflit(String message) {
        return new BusinessException(message, HttpStatus.CONFLICT);
    }

    /** Convertit l'inscription en DTO avec son statut réel au moment de l'appel. */
    private InscriptionExamenDto toDto(InscriptionExamen i, LocalDateTime maintenant) {
        return mapper.toDto(i, statutEffectif(i, maintenant));
    }
}
