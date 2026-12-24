package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;

/**
 * Annulation (candidat / moniteur) ou absence : la réservation est clôturée et le remboursement
 * est créé EN_ATTENTE. Rien n'est exécuté automatiquement : l'administrateur valide ensuite
 * le remboursement du candidat (passerelle) et l'indemnité du moniteur (crédit du portefeuille).
 */
@Service
public class GestionAnnulationServiceImpl implements GestionAnnulationService {

    private final AnnulationService annulationService;

    public GestionAnnulationServiceImpl(AnnulationService annulationService) {
        this.annulationService = annulationService;
    }

    @Override
    public AnnulationDto annulerParCandidat(Utilisateur candidat, Integer reservationId) {
        return finaliser(annulationService.annulerParCandidat(candidat, reservationId));
    }

    @Override
    public AnnulationDto annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif) {
        return finaliser(annulationService.annulerParMoniteur(moniteur, reservationId, motif));
    }

    @Override
    public AnnulationDto signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire) {
        return finaliser(annulationService.signalerAbsence(moniteur, reservationId, commentaire));
    }

    private AnnulationDto finaliser(AnnulationService.Resultat resultat) {
        // Remboursement laissé EN_ATTENTE : exécuté seulement quand l'administrateur le valide.
        return annulationService.detail(resultat.annulationId());
    }
}