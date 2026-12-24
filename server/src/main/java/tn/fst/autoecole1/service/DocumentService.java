package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;
import tn.fst.autoecole1.service.crud.CrudOperations;

public interface DocumentService extends CrudOperations<DocumentRequest, DocumentDto> {
}
