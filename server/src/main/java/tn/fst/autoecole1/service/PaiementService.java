package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementRequest;
import tn.fst.autoecole1.service.crud.CrudOperations;

public interface PaiementService extends CrudOperations<PaiementRequest, PaiementDto> {
}
