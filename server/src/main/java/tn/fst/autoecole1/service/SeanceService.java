package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceDto;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceRequest;
import tn.fst.autoecole1.service.crud.CrudOperations;

public interface SeanceService extends CrudOperations<SeanceRequest, SeanceDto> {
}
