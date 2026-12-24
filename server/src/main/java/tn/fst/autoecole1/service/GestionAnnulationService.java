package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ApercuAnnulation;
import tn.fst.autoecole1.dto.finance.FinanceDtos.MotifRequest;
import tn.fst.autoecole1.dto.finance.FinanceDtos.Politique;

public interface GestionAnnulationService {

    Politique politique();

    ApercuAnnulation apercuCandidat(Integer reservationId);

    AnnulationDto annulerParCandidat(Integer reservationId);

    List<AnnulationDto> mesAnnulationsCandidat();

    AnnulationDto annulerParMoniteur(Integer reservationId, MotifRequest request);

    AnnulationDto signalerAbsence(Integer reservationId, MotifRequest request);

    List<AnnulationDto> mesAnnulationsMoniteur();

    List<AnnulationDto> toutes();

    AnnulationDto validerIndemnite(Integer annulationId);

    AnnulationDto annulerParCandidat(Utilisateur candidat, Integer reservationId);

    AnnulationDto annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif);

    AnnulationDto signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire);
}
