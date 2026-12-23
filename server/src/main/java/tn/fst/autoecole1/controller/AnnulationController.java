package tn.fst.autoecole1.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.config.AnnulationProperties;
import tn.fst.autoecole1.config.TarificationProperties;
import tn.fst.autoecole1.dto.finance.FinanceDtos.*;
import tn.fst.autoecole1.service.*;
import tn.fst.autoecole1.service.paiement.PasserellePaiement;
import tn.fst.autoecole1.service.paiement.PasserellePaiementResolver;

import java.util.List;

/**
 * Annulations et absences. Les montants ne sont JAMAIS reçus du frontend :
 * ils sont calculés côté serveur à partir du paiement enregistré.
 */
@RestController
@RequestMapping("/api/annulations")
@CrossOrigin(origins = "*")
public class AnnulationController {

    private final CurrentUserService currentUser;
    private final AnnulationService annulationService;
    private final GestionAnnulationService gestionAnnulation;
    private final AnnulationProperties annulationProperties;
    private final TarificationProperties tarificationProperties;
    private final PasserellePaiementResolver passerelles;

    public AnnulationController(CurrentUserService currentUser,
                                AnnulationService annulationService,
                                GestionAnnulationService gestionAnnulation,
                                AnnulationProperties annulationProperties,
                                TarificationProperties tarificationProperties,
                                PasserellePaiementResolver passerelles) {
        this.currentUser = currentUser;
        this.annulationService = annulationService;
        this.gestionAnnulation = gestionAnnulation;
        this.annulationProperties = annulationProperties;
        this.tarificationProperties = tarificationProperties;
        this.passerelles = passerelles;
    }

    /** Règles en vigueur (affichage). */
    @GetMapping("/politique")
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

    // ---------------------------------------------------------------- Candidat

    @GetMapping("/reservations/{reservationId}/apercu")
    public ApercuAnnulation apercu(@PathVariable Integer reservationId) {
        Utilisateur candidat = currentUser.requireRole(Role.eleve);
        return annulationService.apercuCandidat(candidat, reservationId);
    }

    @PostMapping("/reservations/{reservationId}/candidat")
    public ResponseEntity<AnnulationDto> annulerParCandidat(
            @PathVariable Integer reservationId) {
        Utilisateur candidat = currentUser.requireRole(Role.eleve);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestionAnnulation.annulerParCandidat(candidat, reservationId));
    }

    @GetMapping("/me")
    public List<AnnulationDto> mesAnnulations() {
        Utilisateur candidat = currentUser.requireRole(Role.eleve);
        return annulationService.duCandidat(candidat.getId());
    }

    // ---------------------------------------------------------------- Moniteur

    @PostMapping("/reservations/{reservationId}/moniteur")
    public ResponseEntity<AnnulationDto> annulerParMoniteur(
            @PathVariable Integer reservationId,
            @RequestBody(required = false) MotifRequest request) {
        Utilisateur moniteur = currentUser.requireRole(Role.moniteur);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestionAnnulation.annulerParMoniteur(moniteur, reservationId,
                        request == null ? null : request.motif()));
    }

    @PostMapping("/reservations/{reservationId}/absence")
    public ResponseEntity<AnnulationDto> signalerAbsence(
            @PathVariable Integer reservationId,
            @RequestBody(required = false) MotifRequest request) {
        Utilisateur moniteur = currentUser.requireRole(Role.moniteur);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestionAnnulation.signalerAbsence(moniteur, reservationId,
                        request == null ? null : request.motif()));
    }

    @GetMapping("/moniteur/me")
    public List<AnnulationDto> annulationsMoniteur() {
        Utilisateur moniteur = currentUser.requireRole(Role.moniteur);
        return annulationService.duMoniteur(moniteur.getId());
    }

    // ---------------------------------------------------------------- Administrateur

    @GetMapping
    public List<AnnulationDto> toutes() {
        currentUser.requireRole(Role.admin);
        return annulationService.toutes();
    }

    /** Validation par l'administrateur de l'indemnité du moniteur (créditée sur son portefeuille). */
    @PostMapping("/{annulationId}/indemnite/valider")
    public AnnulationDto validerIndemnite(@PathVariable Integer annulationId) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        return annulationService.validerIndemnite(admin, annulationId);
    }
}
