package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.Role;
=======
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.config.AnnulationProperties;
import tn.fst.autoecole1.config.TarificationProperties;
import tn.fst.autoecole1.dto.finance.FinanceDtos.AnnulationDto;
import tn.fst.autoecole1.dto.finance.FinanceDtos.ApercuAnnulation;
import tn.fst.autoecole1.dto.finance.FinanceDtos.MotifRequest;
import tn.fst.autoecole1.dto.finance.FinanceDtos.Politique;
import tn.fst.autoecole1.service.paiement.PasserellePaiement;
import tn.fst.autoecole1.service.paiement.PasserellePaiementResolver;

import java.util.List;

<<<<<<< HEAD
/**
 * Annulation (candidat / moniteur) ou absence : la réservation est clôturée et le remboursement
 * est créé EN_ATTENTE. Rien n'est exécuté automatiquement : l'administrateur valide ensuite
 * le remboursement du candidat (passerelle) et l'indemnité du moniteur (crédit du portefeuille).
 *
 * <p>Volontairement non transactionnel : l'utilisateur est lu et son rôle vérifié AVANT la transaction
 * d'AnnulationService, dont le verrou sur la réservation doit précéder toute autre lecture.
 */
@Service
public class GestionAnnulationService {

    private final AnnulationService annulationService;
    private final CurrentUserService currentUser;
    private final AnnulationProperties annulationProperties;
    private final TarificationProperties tarificationProperties;
    private final PasserellePaiementResolver passerelles;

    public GestionAnnulationService(AnnulationService annulationService,
                                    CurrentUserService currentUser,
                                    AnnulationProperties annulationProperties,
                                    TarificationProperties tarificationProperties,
                                    PasserellePaiementResolver passerelles) {
        this.annulationService = annulationService;
        this.currentUser = currentUser;
        this.annulationProperties = annulationProperties;
        this.tarificationProperties = tarificationProperties;
        this.passerelles = passerelles;
    }

    // ---------------------------------------------------------------- Utilisateur connecté

    /** Règles en vigueur (affichage). */
    public Politique politique() {
        currentUser.requireUser();
        PasserellePaiement passerelle = passerelles.active();
        AnnulationProperties p = annulationProperties;
        return new Politique(
                p.getSeuilRemboursementTotalHeures(),
                p.getSeuilRemboursementPartielHeures(),
                p.getPourcentageRemboursementTotal(),
                p.getPourcentageRemboursementPartiel(),
                p.getPourcentageRemboursementTardif(),
                p.getPourcentageRemboursementAnnulationMoniteur(),
                p.getPourcentageIndemniteAbsence(),
                tarificationProperties.getPrixHeureConduite(),
                passerelle.code(),
                passerelle.estSimulee());
    }

    public ApercuAnnulation apercuCandidat(Integer reservationId) {
        return annulationService.apercuCandidat(currentUser.requireRole(Role.eleve), reservationId);
    }

    public AnnulationDto annulerParCandidat(Integer reservationId) {
        return annulerParCandidat(currentUser.requireRole(Role.eleve), reservationId);
    }

    public List<AnnulationDto> mesAnnulationsCandidat() {
        return annulationService.duCandidat(currentUser.requireRole(Role.eleve).getId());
    }

    public AnnulationDto annulerParMoniteur(Integer reservationId, MotifRequest request) {
        return annulerParMoniteur(currentUser.requireRole(Role.moniteur), reservationId, motif(request));
    }

    public AnnulationDto signalerAbsence(Integer reservationId, MotifRequest request) {
        return signalerAbsence(currentUser.requireRole(Role.moniteur), reservationId, motif(request));
    }

    public List<AnnulationDto> mesAnnulationsMoniteur() {
        return annulationService.duMoniteur(currentUser.requireRole(Role.moniteur).getId());
    }

    public List<AnnulationDto> toutes() {
        currentUser.requireRole(Role.admin);
        return annulationService.toutes();
    }

    /** Validation par l'administrateur de l'indemnité du moniteur (créditée sur son portefeuille). */
    public AnnulationDto validerIndemnite(Integer annulationId) {
        return annulationService.validerIndemnite(currentUser.requireRole(Role.admin), annulationId);
    }

    private static String motif(MotifRequest request) {
        return request == null ? null : request.motif();
    }

    // ---------------------------------------------------------------- Utilisateur donné

    public AnnulationDto annulerParCandidat(Utilisateur candidat, Integer reservationId) {
        return finaliser(annulationService.annulerParCandidat(candidat, reservationId));
    }

    public AnnulationDto annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif) {
        return finaliser(annulationService.annulerParMoniteur(moniteur, reservationId, motif));
    }

    public AnnulationDto signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire) {
        return finaliser(annulationService.signalerAbsence(moniteur, reservationId, commentaire));
    }

    private AnnulationDto finaliser(AnnulationService.Resultat resultat) {
        // Remboursement laissé EN_ATTENTE : exécuté seulement quand l'administrateur le valide.
        return annulationService.detail(resultat.annulationId());
    }
}
=======
public interface GestionAnnulationService {

    AnnulationDto annulerParCandidat(Utilisateur candidat, Integer reservationId);

    AnnulationDto annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif);

    AnnulationDto signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
