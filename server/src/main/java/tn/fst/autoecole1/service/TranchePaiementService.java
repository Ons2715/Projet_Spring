package tn.fst.autoecole1.service;

import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.TranchePaiement;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.TranchePaiementRequest;
import tn.fst.autoecole1.mapper.PaiementMapper;
import tn.fst.autoecole1.repository.TranchePaiementRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class TranchePaiementService extends CrudService<TranchePaiement, TranchePaiementRequest, TranchePaiementDto> {

    private final LiensEntites liens;
    private final PaiementMapper mapper;

    public TranchePaiementService(TranchePaiementRepository repository, CurrentUserService currentUser,
            LiensEntites liens, PaiementMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    /** Tranche de paiement vide, à remplir par appliquer(). */
    @Override
    protected TranchePaiement nouvelleEntite() {
        return new TranchePaiement();
    }

    /** Recopie la requête dans la tranche et la rattache à son élève. */
    @Override
    protected void appliquer(TranchePaiement e, TranchePaiementRequest r) {
        mapper.appliquer(r, liens.eleve(r.eleveId()), e);
    }

    /** Convertit la tranche de paiement en DTO. */
    @Override
    protected TranchePaiementDto versDto(TranchePaiement e) {
        return mapper.toDto(e);
    }
}
