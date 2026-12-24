package tn.fst.autoecole1.service;

import org.springframework.data.domain.Page;
<<<<<<< HEAD
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.FormationRequest;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.FormationMapper;
import tn.fst.autoecole1.repository.FormationRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class FormationService extends CrudService<Formation, FormationRequest, FormationDto> {

    private final FormationRepository formationRepository;
    private final FormationMapper mapper;

    public FormationService(FormationRepository formationRepository, CurrentUserService currentUser, FormationMapper mapper) {
        super(formationRepository, currentUser);
        this.formationRepository = formationRepository;
        this.mapper = mapper;
    }

    /** Le catalogue est public : il est consulté avant la création du compte. */
    @Override
    protected void autoriserLecture() { }

    @Transactional(readOnly = true)
    public Page<FormationDto> paginer(int page, int size, String sortBy) {
        int taille = Math.min(Math.max(size, 1), 100);
        try {
            return formationRepository
                    .findAll(PageRequest.of(Math.max(page, 0), taille, Sort.by(sortBy).ascending()))
                    .map(mapper::toDto);
        } catch (PropertyReferenceException e) {
            throw new BusinessException("Critère de tri invalide.", HttpStatus.BAD_REQUEST);
        }
    }

    @Override
    protected Formation nouvelleEntite() {
        return new Formation();
    }

    @Override
    protected void appliquer(Formation e, FormationRequest r) {
        boolean nomPris = e.getId() == null ? formationRepository.existsByNom(r.nom())
                : formationRepository.existsByNomAndIdNot(r.nom(), e.getId());
        if (nomPris) {
            throw new BusinessException("Une formation porte déjà ce nom.", HttpStatus.CONFLICT);
        }
        mapper.appliquer(r, e);
    }

    @Override
    protected FormationDto versDto(Formation e) {
        return mapper.toDto(e);
    }
}
=======
import tn.fst.autoecole1.Entity.Formation;
import java.util.List;

public interface FormationService {

    List<Formation> getAllFormations();

    Page<Formation> getFormationsPaginees(int page, int size, String sortBy);

    Formation getFormationById(Integer id);

    Formation saveFormation(Formation formation);

    Formation updateFormation(Integer id, Formation formation);

    void deleteFormation(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
