package tn.fst.autoecole1.service;

import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ConfirmationManuelleRequest;
import tn.fst.autoecole1.dto.finance.FinanceDtos.PortefeuilleDetail;
import tn.fst.autoecole1.dto.finance.FinanceDtos.PortefeuilleDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.RemboursementDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.VersementDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.VersementRequest;

import java.util.List;

/**
 * Portefeuilles et remboursements vus par l'utilisateur connecté : vérifie son rôle, puis délègue.
 *
 * <p>Volontairement non transactionnel : l'utilisateur est lu AVANT la transaction du service appelé,
 * dont les verrous doivent précéder toute autre lecture.
 */
@Service
public class GestionFinanceService {

    private final CurrentUserService currentUser;
    private final PortefeuilleService portefeuilleService;
    private final RemboursementService remboursementService;

    public GestionFinanceService(CurrentUserService currentUser, PortefeuilleService portefeuilleService,
                                 RemboursementService remboursementService) {
        this.currentUser = currentUser;
        this.portefeuilleService = portefeuilleService;
        this.remboursementService = remboursementService;
    }

    // ---------------------------------------------------------------- Portefeuilles

    /** Portefeuille du moniteur connecté UNIQUEMENT. */
    public PortefeuilleDetail monPortefeuille() {
        return portefeuilleService.detail(currentUser.requireRole(Role.moniteur).getId());
    }

    public List<PortefeuilleDto> portefeuilles() {
        currentUser.requireRole(Role.admin);
        return portefeuilleService.tous();
    }

    public PortefeuilleDetail portefeuille(Integer moniteurId) {
        currentUser.requireRole(Role.admin);
        return portefeuilleService.detail(moniteurId);
    }

    public List<VersementDto> versements() {
        currentUser.requireRole(Role.admin);
        return portefeuilleService.tousLesVersements();
    }

    public VersementDto enregistrerVersement(Integer moniteurId, VersementRequest request) {
        return portefeuilleService.enregistrerVersement(currentUser.requireRole(Role.admin), moniteurId, request);
    }

    // ---------------------------------------------------------------- Remboursements

    public List<RemboursementDto> mesRemboursements() {
        return remboursementService.duCandidat(currentUser.requireRole(Role.eleve).getId());
    }

    public List<RemboursementDto> remboursementsDuCandidat(Integer eleveId) {
        currentUser.requireRole(Role.admin);
        return remboursementService.duCandidat(eleveId);
    }

    public List<RemboursementDto> remboursements() {
        currentUser.requireRole(Role.admin);
        return remboursementService.tous();
    }

    /** Exécute auprès de la passerelle un remboursement en attente ou en échec. */
    public RemboursementDto executerRemboursement(Integer id) {
        return remboursementService.relancer(currentUser.requireRole(Role.admin), id);
    }

    /** Confirmation manuelle d'un remboursement réalisé hors passerelle (référence obligatoire). */
    public RemboursementDto confirmerRemboursement(Integer id, ConfirmationManuelleRequest request) {
        return remboursementService.confirmerManuellement(currentUser.requireRole(Role.admin), id,
                request == null ? null : request.referenceTransaction());
    }
}
