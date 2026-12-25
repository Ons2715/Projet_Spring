package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.Role;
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

/**
 * Annulation (candidat / moniteur) ou absence : la réservation est clôturée et le remboursement
 * est créé EN_ATTENTE. Rien n'est exécuté automatiquement : l'administrateur valide ensuite
 * le remboursement du candidat (passerelle) et l'indemnité du moniteur (crédit du portefeuille).
 *
 * <p>Volontairement non transactionnel : l'utilisateur est lu et son rôle vérifié AVANT la transaction
 * d'AnnulationService, dont le verrou sur la réservation doit précéder toute autre lecture.
 */
@Service
public class GestionAnnulationServiceImpl implements GestionAnnulationService {

    private final AnnulationService annulationService;
    private final CurrentUserService currentUser;
    private final AnnulationProperties annulationProperties;
    private final TarificationProperties tarificationProperties;
    private final PasserellePaiementResolver passerelles;

    public GestionAnnulationServiceImpl(AnnulationService annulationService,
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
    @Override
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

    /** Vérifie le rôle candidat, puis délègue le calcul à AnnulationService. */
    @Override
    public ApercuAnnulation apercuCandidat(Integer reservationId) {
        return annulationService.apercuCandidat(currentUser.requireRole(Role.eleve), reservationId);
    }

    /** Vérifie le rôle candidat, puis annule la séance. */
    @Override
    public AnnulationDto annulerParCandidat(Integer reservationId) {
        return annulerParCandidat(currentUser.requireRole(Role.eleve), reservationId);
    }

    /** Vérifie le rôle candidat, puis renvoie ses propres annulations. */
    @Override
    public List<AnnulationDto> mesAnnulationsCandidat() {
        return annulationService.duCandidat(currentUser.requireRole(Role.eleve).getId());
    }

    /** Vérifie le rôle moniteur, puis annule la séance avec le motif reçu. */
    @Override
    public AnnulationDto annulerParMoniteur(Integer reservationId, MotifRequest request) {
        return annulerParMoniteur(currentUser.requireRole(Role.moniteur), reservationId, motif(request));
    }

    /** Vérifie le rôle moniteur, puis signale l'absence avec le commentaire reçu. */
    @Override
    public AnnulationDto signalerAbsence(Integer reservationId, MotifRequest request) {
        return signalerAbsence(currentUser.requireRole(Role.moniteur), reservationId, motif(request));
    }

    /** Vérifie le rôle moniteur, puis renvoie les annulations de ses séances. */
    @Override
    public List<AnnulationDto> mesAnnulationsMoniteur() {
        return annulationService.duMoniteur(currentUser.requireRole(Role.moniteur).getId());
    }

    /** Vérifie le rôle administrateur, puis renvoie toutes les annulations. */
    @Override
    public List<AnnulationDto> toutes() {
        currentUser.requireRole(Role.admin);
        return annulationService.toutes();
    }

    /** Validation par l'administrateur de l'indemnité du moniteur (créditée sur son portefeuille). */
    @Override
    public AnnulationDto validerIndemnite(Integer annulationId) {
        return annulationService.validerIndemnite(currentUser.requireRole(Role.admin), annulationId);
    }

    /** Motif contenu dans la requête, ou null si la requête est vide. */
    private static String motif(MotifRequest request) {
        return request == null ? null : request.motif();
    }

    // ---------------------------------------------------------------- Utilisateur donné

    /** Annule la séance du candidat donné et renvoie le détail de l'annulation. */
    @Override
    public AnnulationDto annulerParCandidat(Utilisateur candidat, Integer reservationId) {
        return finaliser(annulationService.annulerParCandidat(candidat, reservationId));
    }

    /** Annule la séance du moniteur donné et renvoie le détail de l'annulation. */
    @Override
    public AnnulationDto annulerParMoniteur(Utilisateur moniteur, Integer reservationId, String motif) {
        return finaliser(annulationService.annulerParMoniteur(moniteur, reservationId, motif));
    }

    /** Signale l'absence pour le moniteur donné et renvoie le détail enregistré. */
    @Override
    public AnnulationDto signalerAbsence(Utilisateur moniteur, Integer reservationId, String commentaire) {
        return finaliser(annulationService.signalerAbsence(moniteur, reservationId, commentaire));
    }

    /** Recharge l'annulation qui vient d'être créée pour la renvoyer au client. */
    private AnnulationDto finaliser(AnnulationService.Resultat resultat) {
        // Remboursement laissé EN_ATTENTE : exécuté seulement quand l'administrateur le valide.
        return annulationService.detail(resultat.annulationId());
    }
}
