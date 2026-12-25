package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.dto.reclamation.ReclamationDto;
import tn.fst.autoecole1.dto.reclamation.ReclamationRequest;
import tn.fst.autoecole1.dto.reclamation.ReclamationStatutDto;

public interface ReclamationService {

    /** Toutes les réclamations (administrateur). */
    List<ReclamationDto> toutes();

    /** Dépose une réclamation au nom de l'utilisateur connecté. */
    ReclamationDto creer(ReclamationRequest request);

    /** Marque une réclamation comme traitée (administrateur). */
    ReclamationStatutDto traiter(Integer id);
}
