package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.dto.reclamation.ReclamationDto;
import tn.fst.autoecole1.dto.reclamation.ReclamationRequest;
import tn.fst.autoecole1.dto.reclamation.ReclamationStatutDto;

public interface ReclamationService {

    List<ReclamationDto> toutes();

    ReclamationDto creer(ReclamationRequest request);

    ReclamationStatutDto traiter(Integer id);
}
