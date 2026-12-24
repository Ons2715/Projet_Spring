package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.repository.FormationRepository;

import java.util.List;

@Service
@Transactional
public class FormationServiceImpl implements FormationService {

    private final FormationRepository formationRepository;

    public FormationServiceImpl(FormationRepository formationRepository) {
        this.formationRepository = formationRepository;
    }

    @Override
    public List<Formation> getAllFormations() {
        return formationRepository.findAll();
    }

    /**
     * Exemple de pagination : renvoie une page de formations.
     *
     * @param page   numéro de la page (commence à 0)
     * @param size   nombre d'éléments par page
     * @param sortBy champ de tri (ex. "id", "nom")
     */
    @Transactional(readOnly = true)
    @Override
    public Page<Formation> getFormationsPaginees(int page, int size, String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).ascending());
        return formationRepository.findAll(pageable);
    }

    @Override
    public Formation getFormationById(Integer id) {
        return formationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Formation introuvable"));
    }

    @Override
    public Formation saveFormation(Formation formation) {
        return formationRepository.save(formation);
    }

    @Override
    public Formation updateFormation(Integer id, Formation formation) {
        getFormationById(id);
        return formationRepository.save(formation);
    }

    @Override
    public void deleteFormation(Integer id) {
        formationRepository.delete(getFormationById(id));
    }
}