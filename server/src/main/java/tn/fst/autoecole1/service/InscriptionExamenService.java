package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Examen;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.examen.ExamenDtos.InscriptionExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ResultatRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.SessionCodeDto;
import java.util.List;
import java.util.Map;

public interface InscriptionExamenService {

    List<SessionCodeDto> sessionsCode(Utilisateur candidat);

<<<<<<< HEAD
    private final InscriptionExamenRepository inscriptionRepository;
    private final ExamenRepository examenRepository;
    private final EleveRepository eleveRepository;
    private final NotificationService notificationService;
    private final ExamenVoucherPdfService examenVoucherPdfService;
    private final Clock clock;
    private final ExamenMapper mapper;

    public InscriptionExamenService(InscriptionExamenRepository inscriptionRepository,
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
=======
    List<InscriptionExamenDto> duCandidat(Utilisateur candidat);

    InscriptionExamenDto demander(Utilisateur candidat, Integer examenId);
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)

    byte[] convocation(Utilisateur candidat, Integer inscriptionId);

    List<InscriptionExamenDto> demandesEnAttente();

    InscriptionExamenDto confirmer(Utilisateur auteur, Integer inscriptionId);

    InscriptionExamenDto refuser(Utilisateur auteur, Integer inscriptionId, String motif);

    InscriptionExamenDto enregistrerResultat(Integer inscriptionId, ResultatRequest request);

    List<Integer> idsDemandesDepassees();

    boolean expirer(Integer inscriptionId);

    Map<Integer, Long> placesOccupees(List<Examen> examens);

<<<<<<< HEAD
    /** Convocation PDF : uniquement pour sa propre inscription confirmée à une session encore programmée. */
    @Transactional(readOnly = true)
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

    @Transactional(readOnly = true)
    public List<InscriptionExamenDto> demandesEnAttente() {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        return inscriptionRepository.findDemandesEnAttente(maintenant).stream()
                .map(i -> toDto(i, maintenant)).toList();
    }

    @Transactional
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

    @Transactional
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

    @Transactional(readOnly = true)
    public List<Integer> idsDemandesDepassees() {
        return inscriptionRepository.findIdsDemandesDepassees(LocalDateTime.now(clock));
    }

    /** Fait expirer la demande si elle est toujours en attente et hors délai ; sinon ne fait rien. */
    @Transactional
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

    private InscriptionExamen verrouiller(Integer id) {
        return inscriptionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Demande d'examen introuvable."));
    }

    private static void verifierReponsePossible(InscriptionExamen inscription, LocalDateTime maintenant) {
        if (inscription.getStatut() == StatutInscriptionExamen.expiree || delaiDepasse(inscription, maintenant)) {
            throw conflit("Le délai de réponse est dépassé : cette demande a expiré.");
        }
        if (inscription.getStatut() != StatutInscriptionExamen.en_attente) {
            throw conflit("Cette demande a déjà été traitée.");
        }
    }

    private static void repondre(InscriptionExamen inscription, Utilisateur auteur, StatutInscriptionExamen statut,
                                 String motif, LocalDateTime maintenant) {
        inscription.setStatut(statut);
        inscription.setMotifRefus(motif);
        inscription.setDateReponse(maintenant);
        inscription.setReponduParId(auteur.getId());
    }

    private static LocalDateTime dateLimite(LocalDateTime dateDemande, Examen examen) {
        LocalDateTime limite = dateDemande.plus(DELAI_REPONSE);
        return limite.isAfter(examen.getDateExamen()) ? examen.getDateExamen() : limite;
    }

    private static boolean delaiDepasse(InscriptionExamen inscription, LocalDateTime maintenant) {
        return inscription.getStatut() == StatutInscriptionExamen.en_attente
                && maintenant.isAfter(inscription.getDateLimiteReponse());
    }

    /** Une demande hors délai est présentée comme expirée même si la tâche planifiée n'est pas encore passée. */
    private static StatutInscriptionExamen statutEffectif(InscriptionExamen inscription, LocalDateTime maintenant) {
        return delaiDepasse(inscription, maintenant) ? StatutInscriptionExamen.expiree : inscription.getStatut();
    }

    private static String limiter(String texte, String champ) {
        String nettoye = texte.trim();
        if (nettoye.length() > TEXTE_MAX) {
            throw new BusinessException(champ + " ne peut pas dépasser " + TEXTE_MAX + " caractères.",
                    HttpStatus.BAD_REQUEST);
        }
        return nettoye;
    }

    private static BusinessException conflit(String message) {
        return new BusinessException(message, HttpStatus.CONFLICT);
    }

    private InscriptionExamenDto toDto(InscriptionExamen i, LocalDateTime maintenant) {
        return mapper.toDto(i, statutEffectif(i, maintenant));
    }
}
=======
    void recalculerDatesLimites(Examen examen);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
