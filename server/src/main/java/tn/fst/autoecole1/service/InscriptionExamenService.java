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

    List<InscriptionExamenDto> duCandidat(Utilisateur candidat);

    InscriptionExamenDto demander(Utilisateur candidat, Integer examenId);

    byte[] convocation(Utilisateur candidat, Integer inscriptionId);

    List<InscriptionExamenDto> demandesEnAttente();

    InscriptionExamenDto confirmer(Utilisateur auteur, Integer inscriptionId);

    InscriptionExamenDto refuser(Utilisateur auteur, Integer inscriptionId, String motif);

    InscriptionExamenDto enregistrerResultat(Integer inscriptionId, ResultatRequest request);

    List<Integer> idsDemandesDepassees();

    boolean expirer(Integer inscriptionId);

    Map<Integer, Long> placesOccupees(List<Examen> examens);

    void recalculerDatesLimites(Examen examen);
}
