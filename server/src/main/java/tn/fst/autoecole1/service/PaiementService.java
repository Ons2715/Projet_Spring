package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementDto;
import tn.fst.autoecole1.dto.finance.PaiementDtos.PaiementRequest;
import tn.fst.autoecole1.mapper.PaiementMapper;
import tn.fst.autoecole1.repository.PaiementRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class PaiementService extends CrudService<Paiement, PaiementRequest, PaiementDto> {

    private final LiensEntites liens;
    private final PaiementMapper mapper;

    public PaiementService(PaiementRepository repository, CurrentUserService currentUser,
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
=======
import tn.fst.autoecole1.Entity.Paiement;
import java.util.List;

public interface PaiementService {

    List<Paiement> getAllPaiements();

    Paiement getPaiementById(Integer id);

    Paiement savePaiement(Paiement paiement);

    Paiement updatePaiement(Integer id, Paiement paiement);

    void deletePaiement(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
