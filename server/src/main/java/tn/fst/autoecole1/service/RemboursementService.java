package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import java.util.List;

public interface RemboursementService {

    String PASSERELLE_MANUELLE = "manuel";

    RemboursementDto traiter(Integer remboursementId);

    RemboursementDto relancer(Utilisateur admin, Integer remboursementId);

    RemboursementDto confirmerManuellement(Utilisateur admin, Integer remboursementId, String reference);

    List<RemboursementDto> tous();

    List<RemboursementDto> duCandidat(Integer eleveId);
}
