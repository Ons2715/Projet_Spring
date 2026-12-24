package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
=======
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ApercuAnnulation;
<<<<<<< HEAD
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.FinanceMapper;
=======
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
import tn.fst.autoecole1.repository.*;
import java.util.List;

<<<<<<< HEAD
/**
 * Annulations (candidat / moniteur) et absences : statut de la réservation, calcul financier,
 * demande de remboursement, crédit de l'indemnité et notifications, dans une seule transaction.
 */
@Service
public class AnnulationService {

    private static final int MOTIF_MAX = 1000;
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final ReservationRepository reservationRepository;
    private final AnnulationRepository annulationRepository;
    private final PaiementRepository paiementRepository;
    private final RemboursementRepository remboursementRepository;
    private final PolitiqueAnnulation politique;
    private final PortefeuilleService portefeuilleService;
    private final NotificationService notificationService;
    private final Clock clock;
    private final FinanceMapper mapper;

    public AnnulationService(ReservationRepository reservationRepository,
                             AnnulationRepository annulationRepository,
                             PaiementRepository paiementRepository,
                             RemboursementRepository remboursementRepository,
                             PolitiqueAnnulation politique,
                             PortefeuilleService portefeuilleService,
                             NotificationService notificationService,
                             Clock clock,
                             FinanceMapper mapper) {
        this.reservationRepository = reservationRepository;
        this.annulationRepository = annulationRepository;
        this.paiementRepository = paiementRepository;
        this.remboursementRepository = remboursementRepository;
        this.politique = politique;
        this.portefeuilleService = portefeuilleService;
        this.notificationService = notificationService;
        this.clock = clock;
        this.mapper = mapper;
    }
=======
public interface AnnulationService {
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)

    /** Résultat interne : l'annulation créée et l'éventuel remboursement à exécuter. */
    record Resultat(Integer annulationId, Integer remboursementId) { }

    ApercuAnnulation apercuCandidat(Utilisateur candidat, Integer reservationId);

    Resultat annulerParCandidat(Utilisateur candidat, Integer reservationId);

    Resultat annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif);

    Resultat signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire);

    AnnulationDto validerIndemnite(Utilisateur admin, Integer annulationId);

    AnnulationDto detail(Integer annulationId);

    List<AnnulationDto> toutes();

    List<AnnulationDto> duCandidat(Integer eleveId);

    List<AnnulationDto> duMoniteur(Integer moniteurId);
}