package tn.fst.autoecole1.service;

import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;

/**
 * Orchestration (volontairement NON transactionnelle) :
 *  1. annulation + demande de remboursement EN_ATTENTE + indemnité, validées ensemble ;
 *  2. puis appel de la passerelle dans une transaction séparée.
 * Ainsi un échec de la passerelle ne peut ni annuler l'annulation, ni marquer un remboursement effectué.
 */
@Service
public class GestionAnnulationService {

    private final AnnulationService annulationService;
    private final RemboursementService remboursementService;

    public GestionAnnulationService(AnnulationService annulationService, RemboursementService remboursementService) {
        this.annulationService = annulationService;
        this.remboursementService = remboursementService;
    }

    public AnnulationDto annulerParCandidat(Utilisateur candidat, Integer reservationId) {
        return finaliser(annulationService.annulerParCandidat(candidat, reservationId));
    }

    public AnnulationDto annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif) {
        return finaliser(annulationService.annulerParMoniteur(moniteur, reservationId, motif));
    }

    public AnnulationDto signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire) {
        return finaliser(annulationService.signalerAbsence(moniteur, reservationId, commentaire));
    }

    private AnnulationDto finaliser(AnnulationService.Resultat resultat) {
        if (resultat.remboursementId() != null) {
            remboursementService.traiter(resultat.remboursementId());
        }
        return annulationService.detail(resultat.annulationId());
    }
}
