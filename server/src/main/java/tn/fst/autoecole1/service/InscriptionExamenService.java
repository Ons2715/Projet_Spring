package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Examen;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.examen.ExamenDtos.InscriptionExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ResultatRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.SessionCodeDto;
import java.util.List;
import java.util.Map;

public interface InscriptionExamenService {

    /** Sessions du code à venir, avec les places restantes et le statut du candidat pour chacune. */
    List<SessionCodeDto> sessionsCode(Utilisateur candidat);

    /** Demandes d'examen d'un candidat. */
    List<InscriptionExamenDto> duCandidat(Utilisateur candidat);

    /** Crée la demande d'inscription d'un candidat à une session du code. */
    InscriptionExamenDto demander(Utilisateur candidat, Integer examenId);

    /** Convocation PDF d'une inscription confirmée du candidat. */
    byte[] convocation(Utilisateur candidat, Integer inscriptionId);

    /** Demandes qui attendent encore une réponse. */
    List<InscriptionExamenDto> demandesEnAttente();

    /** Accepte une demande et prévient le candidat. */
    InscriptionExamenDto confirmer(Utilisateur auteur, Integer inscriptionId);

    /** Refuse une demande avec un motif obligatoire et prévient le candidat. */
    InscriptionExamenDto refuser(Utilisateur auteur, Integer inscriptionId, String motif);

    /** Enregistre la présence, la note et la remarque d'un candidat après le début de l'examen. */
    InscriptionExamenDto enregistrerResultat(Integer inscriptionId, ResultatRequest request);

    /** Ids des demandes restées sans réponse après leur date limite. */
    List<Integer> idsDemandesDepassees();

    /** Fait expirer une demande hors délai ; renvoie true si elle a expiré. */
    boolean expirer(Integer inscriptionId);

    /** Nombre de places occupées par id d'examen (absent = aucune). */
    Map<Integer, Long> placesOccupees(List<Examen> examens);

    /** Recalcule la date limite de réponse des demandes en attente après un changement de date de l'examen. */
    void recalculerDatesLimites(Examen examen);
}
