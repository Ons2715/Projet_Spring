package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface SeanceValidationService {

    record Resultat(Integer reservationId,
                    String voucherId,
                    String candidatNom,
                    String candidatTelephone,
                    String formation,
                    LocalDateTime dateSeance,
                    int dureeMinutes,
                    String mode,
                    LocalDateTime dateValidation,
                    BigDecimal heuresEffectuees) { }

    /** Valide la présence à une séance du moniteur, par QR code s'il est fourni, sinon par code saisi. */
    Resultat valider(Utilisateur moniteur, String contenuQr, String codeSaisi);
}