package tn.fst.autoecole1.service.Impl;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Document;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.DocumentMapper;
import tn.fst.autoecole1.repository.DocumentRepository;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.DocumentService;
import tn.fst.autoecole1.service.LiensEntites;

import java.util.List;

@Service
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository repository;
    private final CurrentUserService currentUser;
    private final LiensEntites liens;
    private final DocumentMapper mapper;

    public DocumentServiceImpl(DocumentRepository repository, CurrentUserService currentUser,
            LiensEntites liens, DocumentMapper mapper) {
        this.repository = repository;
        this.currentUser = currentUser;
        this.liens = liens;
        this.mapper = mapper;
    }

    /** Tous les documents (administrateur). */
    @Transactional(readOnly = true)
    public List<DocumentDto> lister() {
        currentUser.requireRole(Role.admin);
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    /** Le document qui a cet id (administrateur). */
    @Transactional(readOnly = true)
    public DocumentDto detail(@NonNull Integer id) {
        currentUser.requireRole(Role.admin);
        return mapper.toDto(trouver(id));
    }

    /** Crée un document et le rattache à son utilisateur (administrateur). */
    public DocumentDto creer(@NonNull DocumentRequest request) {
        currentUser.requireRole(Role.admin);
        return mapper.toDto(repository.saveAndFlush(creerEntite(request)));
    }

    /** Modifie un document existant (administrateur). */
    public DocumentDto modifier(@NonNull Integer id, @NonNull DocumentRequest request) {
        currentUser.requireRole(Role.admin);
        return mapper.toDto(repository.saveAndFlush(modifierEntite(id, request)));
    }

    /** Supprime un document (administrateur) ; erreur 409 si d'autres données y sont liées. */
    public void supprimer(@NonNull Integer id) {
        currentUser.requireRole(Role.admin);
        repository.delete(trouver(id));
        try {
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException("Suppression impossible : cet élément est lié à d'autres données.",
                    HttpStatus.CONFLICT);
        }
    }

    /** Construit un nouveau document à partir de la requête, sans l'enregistrer. */
    @NonNull
    private Document creerEntite(@NonNull DocumentRequest request) {
        Document document = new Document();
        mapper.appliquer(request, liens.utilisateur(request.utilisateurId()), document);
        return document;
    }

    /** Recopie la requête dans le document existant, sans l'enregistrer. */
    @NonNull
    private Document modifierEntite(@NonNull Integer id, @NonNull DocumentRequest request) {
        Document document = trouver(id);
        mapper.appliquer(request, liens.utilisateur(request.utilisateurId()), document);
        return document;
    }

    /** Cherche le document par son id, ou lève une erreur « introuvable ». */
    @NonNull
    private Document trouver(@NonNull Integer id) {
        Document document = repository.findById(id).orElse(null);
        if (document == null) {
            throw new NotFoundException("Élément introuvable.");
        }
        return document;
    }
}
