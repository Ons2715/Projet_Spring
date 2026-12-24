package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Document;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;
import tn.fst.autoecole1.mapper.DocumentMapper;
import tn.fst.autoecole1.repository.DocumentRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class DocumentService extends CrudService<Document, DocumentRequest, DocumentDto> {

    private final LiensEntites liens;
    private final DocumentMapper mapper;

    public DocumentService(DocumentRepository repository, CurrentUserService currentUser,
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
=======
import tn.fst.autoecole1.Entity.Document;
import java.util.List;

public interface DocumentService {

    List<Document> getAllDocuments();

    Document getDocumentById(Integer id);

    Document saveDocument(Document document);

    Document updateDocument(Integer id, Document document);

    void deleteDocument(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
