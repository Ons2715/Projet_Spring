package tn.fst.autoecole1.service;

import org.springframework.data.domain.Page;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationRequest;
import tn.fst.autoecole1.service.crud.CrudOperations;

public interface FormationService extends CrudOperations<FormationRequest, FormationDto> {

    /** Une page du catalogue des formations, triée par ordre croissant sur le champ sortBy. */
    Page<FormationDto> paginer(int page, int size, String sortBy);
}
