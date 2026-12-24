package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.dto.moniteur.MoniteurAssigneDto;
import tn.fst.autoecole1.mapper.MoniteurMapper;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.MoniteurRepository;

@Service
public class MoniteurService {

    private final MoniteurRepository moniteurRepository;
    private final EleveRepository eleveRepository;
    private final CurrentUserService currentUser;
    private final MoniteurMapper mapper;

    public MoniteurService(MoniteurRepository moniteurRepository, EleveRepository eleveRepository,
                           CurrentUserService currentUser,
                           MoniteurMapper mapper) {
        this.moniteurRepository = moniteurRepository;
        this.eleveRepository = eleveRepository;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    /** Moniteur attitré de l'élève connecté : le premier moniteur de sa formation. */
    @Transactional(readOnly = true)
    public MoniteurAssigneDto moniteurAssigne() {
        Eleve eleve = eleveRepository.findByIdWithFormation(currentUser.requireUser().getId()).orElse(null);
        Formation formation = eleve == null ? null : eleve.getFormation();
        if (formation == null) {
            return mapper.aucun("");
        }
        return moniteurRepository.findWithUserByFormationId(formation.getId()).stream()
                .findFirst()
                .map(moniteur -> mapper.toAssigne(moniteur, formation))
                .orElseGet(() -> mapper.aucun(formation.getNom()));
    }
}
=======
import tn.fst.autoecole1.Entity.Moniteur;
import java.util.List;

public interface MoniteurService {

    List<Moniteur> getAllMoniteurs();

    Moniteur getMoniteurById(Integer id);

    Moniteur saveMoniteur(Moniteur moniteur);

    Moniteur updateMoniteur(Integer id, Moniteur moniteur);

    void deleteMoniteur(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
