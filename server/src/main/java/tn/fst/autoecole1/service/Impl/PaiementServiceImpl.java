package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementRequest;
import tn.fst.autoecole1.mapper.PaiementMapper;
import tn.fst.autoecole1.repository.PaiementRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class PaiementServiceImpl extends CrudService<Paiement, PaiementRequest, PaiementDto> implements PaiementService {

    private final LiensEntites liens;
    private final PaiementMapper mapper;

    public PaiementServiceImpl(PaiementRepository repository, CurrentUserService currentUser,
            LiensEntites liens, PaiementMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    @Override
    protected Paiement nouvelleEntite() {
        return new Paiement();
    }

    @Override
    protected void appliquer(Paiement e, PaiementRequest r) {
        mapper.appliquer(r, liens.tranche(r.trancheId()), liens.eleve(r.eleveId()),
                liens.reservation(r.reservationId()), e);
    }

    @Override
    protected PaiementDto versDto(Paiement e) {
        return mapper.toDto(e);
    }
}
