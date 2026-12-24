package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;
import tn.fst.autoecole1.service.DocumentService;

@RestController
@RequestMapping("/api/documents")
@CrossOrigin(origins = "*")
public class DocumentController extends BaseCrudController<DocumentRequest, DocumentDto> {

    public DocumentController(DocumentService service) {
        super(service);
    }
}
