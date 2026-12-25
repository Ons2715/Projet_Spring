package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Seance;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceDto;
import tn.fst.autoecole1.dto.seance.SeanceDtos.SeanceRequest;
import tn.fst.autoecole1.mapper.SeanceMapper;
import tn.fst.autoecole1.repository.SeanceRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class SeanceServiceImpl extends CrudService<Seance, SeanceRequest, SeanceDto> implements SeanceService {

    private final LiensEntites liens;
    private final SeanceMapper mapper;

    public SeanceServiceImpl(SeanceRepository repository, CurrentUserService currentUser,
            LiensEntites liens, SeanceMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    /** Séance vide, à remplir par appliquer(). */
    @Override
    protected Seance nouvelleEntite() {
        return new Seance();
    }

    /** Recopie la requête dans la séance et la rattache à son élève et à son moniteur. */
    @Override
    protected void appliquer(Seance e, SeanceRequest r) {
        mapper.appliquer(r, liens.eleve(r.eleveId()), liens.moniteur(r.moniteurId()), e);
    }

    /** Convertit la séance en DTO. */
    @Override
    protected SeanceDto versDto(Seance e) {
        return mapper.toDto(e);
    }
}
