package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.dto.formation.FormationDtos.ChoixFormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.ChoixFormationRequest;
import tn.fst.autoecole1.dto.moniteur.CandidatDto;

public interface EleveService {

    List<CandidatDto> mesCandidats();

    ChoixFormationDto choisirFormation(Integer eleveId, ChoixFormationRequest request);
}
