package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Seance;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceDto;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceRequest;
import tn.fst.autoecole1.mapper.SeanceMapper;
import tn.fst.autoecole1.repository.SeanceRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class SeanceService extends CrudService<Seance, SeanceRequest, SeanceDto> {

    private final LiensEntites liens;
    private final SeanceMapper mapper;

    public SeanceService(SeanceRepository repository, CurrentUserService currentUser,
            LiensEntites liens, SeanceMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    @Override
    protected Seance nouvelleEntite() {
        return new Seance();
    }

    @Override
    protected void appliquer(Seance e, SeanceRequest r) {
        mapper.appliquer(r, liens.eleve(r.eleveId()), liens.moniteur(r.moniteurId()), e);
    }

    @Override
    protected SeanceDto versDto(Seance e) {
        return mapper.toDto(e);
    }
}
=======
import tn.fst.autoecole1.Entity.Seance;
import java.util.List;

public interface SeanceService {

    List<Seance> getAllSeances();

    Seance getSeanceById(Integer id);

    Seance saveSeance(Seance seance);

    Seance updateSeance(Integer id, Seance seance);

    void deleteSeance(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
