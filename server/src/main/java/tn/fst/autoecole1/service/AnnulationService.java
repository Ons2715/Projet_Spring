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

    /** Calcule ce que coûterait l'annulation d'une séance, sans l'annuler. */
    ApercuAnnulation apercuCandidat(Utilisateur candidat, Integer reservationId);

    /** Annule la séance d'un candidat ; le remboursement dépend du délai restant avant la séance. */
    Resultat annulerParCandidat(Utilisateur candidat, Integer reservationId);

    /** Annule la séance d'un moniteur, avec un motif obligatoire et sans indemnité pour lui. */
    Resultat annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif);

    /** Signale que le candidat ne s'est pas présenté : il n'est pas remboursé. */
    Resultat signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire);

    /** Valide l'indemnité due au moniteur et la crédite sur son portefeuille. */
    AnnulationDto validerIndemnite(Utilisateur admin, Integer annulationId);

    /** Détail d'une annulation et de son remboursement éventuel. */
    AnnulationDto detail(Integer annulationId);

    /** Toutes les annulations et absences. */
    List<AnnulationDto> toutes();

    /** Annulations et absences des séances d'un candidat. */
    List<AnnulationDto> duCandidat(Integer eleveId);

    /** Annulations et absences des séances d'un moniteur. */
    List<AnnulationDto> duMoniteur(Integer moniteurId);
}
