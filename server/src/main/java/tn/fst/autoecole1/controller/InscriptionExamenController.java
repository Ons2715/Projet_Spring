package tn.fst.autoecole1.controller;

import tn.fst.autoecole1.service.Impl.ExamenVoucherPdfServiceImpl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.examen.ExamenDtos.DemandeRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.InscriptionExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.RefusRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ResultatRequest;
import tn.fst.autoecole1.dto.examen.ExamenDtos.SessionCodeDto;
import tn.fst.autoecole1.service.ExamenVoucherPdfService;
import tn.fst.autoecole1.service.GestionExamenService;

import java.util.List;

/**
 * Demandes d'examen du code. Le candidat et l'auteur de la réponse sont TOUJOURS déduits du token :
 * aucun identifiant d'utilisateur n'est lu dans la requête.
 */
@RestController
@RequestMapping("/api/exam-registrations")
@CrossOrigin(origins = "*")
public class InscriptionExamenController {

    private final GestionExamenService gestionExamen;

    public InscriptionExamenController(GestionExamenService gestionExamen) {
        this.gestionExamen = gestionExamen;
    }

    // ---------------------------------------------------------------- Candidat

    @GetMapping("/sessions-code")
    public List<SessionCodeDto> sessionsCode() {
        return gestionExamen.sessionsCode();
    }

    @GetMapping("/me")
    public List<InscriptionExamenDto> mesDemandes() {
        return gestionExamen.mesDemandes();
    }

    @PostMapping
    public ResponseEntity<InscriptionExamenDto> demander(@RequestBody DemandeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gestionExamen.demander(request));
    }

    // Pas de "produces" : les erreurs (JSON du GlobalExceptionHandler) doivent rester sérialisables.
    @GetMapping("/{id}/voucher")
    public ResponseEntity<byte[]> convocation(@PathVariable Integer id) {
        byte[] pdf = gestionExamen.convocation(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"convocation-" + ExamenVoucherPdfServiceImpl.reference(id) + ".pdf\"")
                .body(pdf);
    }

    // ---------------------------------------------------------------- Administrateur / moniteur

    @GetMapping("/en-attente")
    public List<InscriptionExamenDto> demandesEnAttente() {
        return gestionExamen.demandesEnAttente();
    }

    @PatchMapping("/{id}/confirmer")
    public InscriptionExamenDto confirmer(@PathVariable Integer id) {
        return gestionExamen.confirmer(id);
    }

    @PatchMapping("/{id}/refuser")
    public InscriptionExamenDto refuser(@PathVariable Integer id,
                                        @RequestBody(required = false) RefusRequest request) {
        return gestionExamen.refuser(id, request);
    }

    // ---------------------------------------------------------------- Administrateur

    @PatchMapping("/{id}/resultat")
    public InscriptionExamenDto enregistrerResultat(@PathVariable Integer id,
                                                    @RequestBody ResultatRequest request) {
        return gestionExamen.enregistrerResultat(id, request);
    }
}