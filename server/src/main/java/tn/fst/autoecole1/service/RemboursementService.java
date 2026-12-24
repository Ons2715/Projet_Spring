package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Enum.StatutPaiement;
import tn.fst.autoecole1.Entity.Enum.StatutRemboursement;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Remboursement;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.FinanceMapper;
import tn.fst.autoecole1.repository.RemboursementRepository;
import tn.fst.autoecole1.service.paiement.PasserellePaiement;
import tn.fst.autoecole1.service.paiement.PasserellePaiementResolver;
import tn.fst.autoecole1.service.paiement.ResultatPasserelle;

import java.time.Clock;
import java.time.LocalDateTime;
=======
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
import java.util.List;

public interface RemboursementService {

    String PASSERELLE_MANUELLE = "manuel";

<<<<<<< HEAD
    private final RemboursementRepository remboursementRepository;
    private final PasserellePaiementResolver passerelles;
    private final NotificationService notificationService;
    private final Clock clock;
    private final FinanceMapper mapper;

    public RemboursementService(RemboursementRepository remboursementRepository,
                                PasserellePaiementResolver passerelles,
                                NotificationService notificationService,
                                Clock clock,
                                FinanceMapper mapper) {
        this.remboursementRepository = remboursementRepository;
        this.passerelles = passerelles;
        this.notificationService = notificationService;
        this.clock = clock;
        this.mapper = mapper;
    }
=======
    RemboursementDto traiter(Integer remboursementId);

    RemboursementDto relancer(Utilisateur admin, Integer remboursementId);
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)

    RemboursementDto confirmerManuellement(Utilisateur admin, Integer remboursementId, String reference);

    List<RemboursementDto> tous();

    List<RemboursementDto> duCandidat(Integer eleveId);
}