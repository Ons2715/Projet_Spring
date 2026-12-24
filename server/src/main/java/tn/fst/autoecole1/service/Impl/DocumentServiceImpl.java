package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Document;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;
import tn.fst.autoecole1.mapper.DocumentMapper;
import tn.fst.autoecole1.repository.DocumentRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class DocumentServiceImpl extends CrudService<Document, DocumentRequest, DocumentDto> implements DocumentService {

    private final LiensEntites liens;
    private final DocumentMapper mapper;

    public DocumentServiceImpl(DocumentRepository repository, CurrentUserService currentUser,
            LiensEntites liens, DocumentMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    @Override
    protected Document nouvelleEntite() {
        return new Document();
    }

    @Override
    protected void appliquer(Document e, DocumentRequest r) {
        mapper.appliquer(r, liens.utilisateur(r.utilisateurId()), e);
    }

    @Override
    protected DocumentDto versDto(Document e) {
        return mapper.toDto(e);
    }
}
