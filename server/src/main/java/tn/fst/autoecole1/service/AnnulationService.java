package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ApercuAnnulation;
import tn.fst.autoecole1.repository.*;
import java.util.List;

public interface AnnulationService {

    /** Résultat interne : l'annulation créée et l'éventuel remboursement à exécuter. */
    record Resultat(Integer annulationId, Integer remboursementId) { }

    ApercuAnnulation apercuCandidat(Utilisateur candidat, Integer reservationId);

    Resultat annulerParCandidat(Utilisateur candidat, Integer reservationId);

    Resultat annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif);

    Resultat signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire);

    AnnulationDto validerIndemnite(Utilisateur admin, Integer annulationId);

    AnnulationDto detail(Integer annulationId);

    List<AnnulationDto> toutes();

    List<AnnulationDto> duCandidat(Integer eleveId);

    List<AnnulationDto> duMoniteur(Integer moniteurId);
}
