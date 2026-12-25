package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Enum.StatutPaiement;
import tn.fst.autoecole1.Entity.Enum.StatutRemboursement;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Remboursement;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.FinanceMapper;
import tn.fst.autoecole1.repository.RemboursementRepository;
import tn.fst.autoecole1.service.paiement.PasserellePaiement;
import tn.fst.autoecole1.service.paiement.PasserellePaiementResolver;
import tn.fst.autoecole1.service.paiement.ResultatPasserelle;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Exécution des remboursements via la passerelle.
 * Règle : un remboursement n'est EFFECTUE qu'après confirmation de la passerelle
 * (ou confirmation manuelle d'un administrateur, ex. restitution en espèces).
 */
@Service
public class RemboursementServiceImpl implements RemboursementService {

    private static final Logger LOG = LoggerFactory.getLogger(RemboursementServiceImpl.class);

    private final RemboursementRepository remboursementRepository;
    private final PasserellePaiementResolver passerelles;
    private final NotificationService notificationService;
    private final Clock clock;
    private final FinanceMapper mapper;

    public RemboursementServiceImpl(RemboursementRepository remboursementRepository,
                                PasserellePaiementResolver passerelles,
                                NotificationService notificationService,
                                Clock clock,
                                FinanceMapper mapper) {
        this.remboursementRepository = remboursementRepository;
        this.passerelles = passerelles;
        this.notificationService = notificationService;
        this.clock = clock;
        this.mapper = mapper;
    }

    /**
     * Envoie la demande à la passerelle. Appelé APRÈS la validation de l'annulation
     * (transaction séparée) : un échec de la passerelle n'annule pas l'annulation,
     * il laisse le remboursement en ECHEC, relançable par l'administrateur.
     */
    @Transactional
    @Override
    public RemboursementDto traiter(Integer remboursementId) {
        Remboursement remboursement = remboursementRepository.findByIdForUpdate(remboursementId)
                .orElseThrow(() -> new BusinessException("Remboursement introuvable.", HttpStatus.NOT_FOUND));
        if (remboursement.getStatut() == StatutRemboursement.EFFECTUE) {
            return mapper.toDto(remboursement); // idempotent : jamais de second remboursement
        }

        Paiement paiement = remboursement.getPaiement();
        PasserellePaiement passerelle = passerelles.active();
        remboursement.setPasserelle(passerelle.code());
        remboursement.setTentatives(remboursement.getTentatives() + 1);

        if (!passerelle.supporteRemboursement(paiement.getMethode())) {
            remboursement.setStatut(StatutRemboursement.EN_ATTENTE);
            remboursement.setMessagePasserelle("Le moyen de paiement initial (" + paiement.getMethode()
                    + ") ne permet pas de remboursement automatique : remboursement manuel à confirmer par l'administrateur.");
            return mapper.toDto(remboursement);
        }

        ResultatPasserelle resultat;
        try {
            resultat = passerelle.rembourser(new PasserellePaiement.DemandeRemboursement(
                    paiement.getReference(),
                    paiement.getMethode(),
                    remboursement.getMontant(),
                    "RMB-" + remboursement.getId()));
        } catch (RuntimeException exception) {
            LOG.warn("Erreur passerelle lors du remboursement {}", remboursementId, exception);
            resultat = ResultatPasserelle.echec("Erreur de communication avec la passerelle : " + exception.getMessage());
        }

        remboursement.setMessagePasserelle(resultat.message());
        switch (resultat.statut()) {
            case CONFIRME -> {
                if (resultat.reference() == null || resultat.reference().isBlank()) {
                    // Pas de référence = pas de preuve de confirmation : on ne marque pas effectué.
                    remboursement.setStatut(StatutRemboursement.EN_ATTENTE);
                    remboursement.setMessagePasserelle("Confirmation reçue sans référence de transaction : à vérifier.");
                } else {
                    marquerEffectue(remboursement, resultat.reference(), passerelle.estSimulee(), null);
                }
            }
            case EN_ATTENTE -> remboursement.setStatut(StatutRemboursement.EN_ATTENTE);
            case ECHEC -> remboursement.setStatut(StatutRemboursement.ECHEC);
        }
        return mapper.toDto(remboursement);
    }

    /** Relance par l'administrateur d'un remboursement en échec ou en attente. */
    @Transactional
    @Override
    public RemboursementDto relancer(Utilisateur admin, Integer remboursementId) {
        Remboursement remboursement = remboursementRepository.findByIdForUpdate(remboursementId)
                .orElseThrow(() -> new BusinessException("Remboursement introuvable.", HttpStatus.NOT_FOUND));
        if (remboursement.getStatut() == StatutRemboursement.EFFECTUE) {
            throw new BusinessException("Ce remboursement est déjà effectué.", HttpStatus.CONFLICT);
        }
        remboursement.setTraitePar(admin);
        return traiter(remboursementId);
    }

    /**
     * Confirmation manuelle par l'administrateur (ex. remboursement en espèces ou virement
     * effectué hors passerelle). Une référence de transaction réelle est obligatoire.
     */
    @Transactional
    @Override
    public RemboursementDto confirmerManuellement(Utilisateur admin, Integer remboursementId, String reference) {
        if (reference == null || reference.isBlank()) {
            throw new BusinessException("La référence de la transaction de remboursement est obligatoire.",
                    HttpStatus.BAD_REQUEST);
        }
        Remboursement remboursement = remboursementRepository.findByIdForUpdate(remboursementId)
                .orElseThrow(() -> new BusinessException("Remboursement introuvable.", HttpStatus.NOT_FOUND));
        if (remboursement.getStatut() == StatutRemboursement.EFFECTUE) {
            throw new BusinessException("Ce remboursement est déjà effectué.", HttpStatus.CONFLICT);
        }
        remboursement.setPasserelle(PASSERELLE_MANUELLE);
        remboursement.setMessagePasserelle("Remboursement confirmé manuellement par " + admin.getNom() + ".");
        marquerEffectue(remboursement, reference.trim(), false, admin);
        return mapper.toDto(remboursement);
    }

    /** Tous les remboursements convertis en DTO. */
    @Transactional(readOnly = true)
    @Override
    public List<RemboursementDto> tous() {
        return remboursementRepository.findAllDetailles().stream().map(mapper::toDto).toList();
    }

    /** Remboursements du candidat convertis en DTO. */
    @Transactional(readOnly = true)
    @Override
    public List<RemboursementDto> duCandidat(Integer eleveId) {
        return remboursementRepository.findByEleveId(eleveId).stream().map(mapper::toDto).toList();
    }

    /**
     * Passe le remboursement à EFFECTUE et prévient le candidat. Le paiement devient « remboursé » quand la
     * totalité a été rendue.
     */
    private void marquerEffectue(Remboursement remboursement, String reference, boolean simule, Utilisateur admin) {
        Paiement paiement = remboursement.getPaiement();
        // Somme calculée AVANT le changement de statut (la requête déclenche un flush).
        java.math.BigDecimal totalRembourse = remboursementRepository
                .sumByPaiementIdAndStatut(paiement.getId(), StatutRemboursement.EFFECTUE)
                .add(remboursement.getMontant());

        remboursement.setStatut(StatutRemboursement.EFFECTUE);
        remboursement.setReferenceTransaction(reference);
        remboursement.setDateRemboursement(LocalDateTime.now(clock));
        remboursement.setSimule(simule);
        if (admin != null) {
            remboursement.setTraitePar(admin);
        }

        if (totalRembourse.compareTo(paiement.getMontant()) >= 0) {
            paiement.setStatut(StatutPaiement.rembourse);
        }

        var reservation = remboursement.getAnnulation().getReservation();
        notificationService.notifier(reservation.getEleve().getUtilisateur(), "Remboursement effectué",
                "Votre remboursement de " + remboursement.getMontant() + " DT pour la séance #"
                        + reservation.getId() + " a été effectué (réf. " + reference + ")"
                        + (simule ? " [simulation - environnement de test]." : "."),
                reservation.getId());
    }
}
