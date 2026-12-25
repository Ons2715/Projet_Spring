package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import java.util.List;

public interface RemboursementService {

    String PASSERELLE_MANUELLE = "manuel";

    /** Envoie un remboursement à la passerelle de paiement. */
    RemboursementDto traiter(Integer remboursementId);

    /** Relance un remboursement en attente ou en échec. */
    RemboursementDto relancer(Utilisateur admin, Integer remboursementId);

    /** Confirme un remboursement fait hors passerelle (espèces, virement), avec une référence obligatoire. */
    RemboursementDto confirmerManuellement(Utilisateur admin, Integer remboursementId, String reference);

    /** Tous les remboursements. */
    List<RemboursementDto> tous();

    /** Remboursements d'un candidat. */
    List<RemboursementDto> duCandidat(Integer eleveId);
}
