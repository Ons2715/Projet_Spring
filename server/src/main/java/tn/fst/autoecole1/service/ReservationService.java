package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.CreneauDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCandidatDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationCreeDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationMoniteurDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ReservationRequest;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.TarifDto;
import tn.fst.autoecole1.dto.reservation.ReservationDtos.ValidationRequest;

public interface ReservationService {

    /** Créneaux déjà réservés. */
    List<CreneauDto> creneauxReserves();

    /** Réservations du candidat connecté. */
    List<ReservationCandidatDto> mesReservations();

    /** Séances du moniteur connecté. */
    List<ReservationMoniteurDto> planningMoniteur();

    /** Détail d'une réservation du candidat connecté. */
    ReservationDto detail(Integer id);

    /** Voucher PDF d'une réservation du candidat connecté. */
    byte[] voucher(Integer id);

    /** Prix d'une séance pour une durée comme "2h" ou "120" (minutes). */
    TarifDto tarif(String duree);

    /** Réserve et paie une séance pour le candidat connecté. */
    ReservationCreeDto reserver(ReservationRequest request);

    /** Déplace une séance du candidat connecté. */
    ReservationDto modifier(Integer id, ReservationRequest request);

    /** Valide la présence du candidat avec le QR code du voucher ou le code à 6 chiffres. */
    SeanceValidationService.Resultat validerPresence(ValidationRequest request);
}
