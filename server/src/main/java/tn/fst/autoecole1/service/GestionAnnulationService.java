package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ApercuAnnulation;
import tn.fst.autoecole1.dto.finance.FinanceDtos.MotifRequest;
import tn.fst.autoecole1.dto.finance.FinanceDtos.Politique;

public interface GestionAnnulationService {

    /** Règles d'annulation et de remboursement en vigueur. */
    Politique politique();

    /** Aperçu du remboursement avant que le candidat connecté n'annule sa séance. */
    ApercuAnnulation apercuCandidat(Integer reservationId);

    /** Annule une séance du candidat connecté. */
    AnnulationDto annulerParCandidat(Integer reservationId);

    /** Annulations et absences du candidat connecté. */
    List<AnnulationDto> mesAnnulationsCandidat();

    /** Annule une séance du moniteur connecté. */
    AnnulationDto annulerParMoniteur(Integer reservationId, MotifRequest request);

    /** Signale l'absence du candidat à une séance du moniteur connecté. */
    AnnulationDto signalerAbsence(Integer reservationId, MotifRequest request);

    /** Annulations et absences des séances du moniteur connecté. */
    List<AnnulationDto> mesAnnulationsMoniteur();

    /** Toutes les annulations et absences (administrateur). */
    List<AnnulationDto> toutes();

    /** Valide l'indemnité d'un moniteur (administrateur). */
    AnnulationDto validerIndemnite(Integer annulationId);

    /** Annule une séance pour le candidat passé en paramètre. */
    AnnulationDto annulerParCandidat(Utilisateur candidat, Integer reservationId);

    /** Annule une séance pour le moniteur passé en paramètre. */
    AnnulationDto annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif);

    /** Signale une absence pour le moniteur passé en paramètre. */
    AnnulationDto signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire);
}
