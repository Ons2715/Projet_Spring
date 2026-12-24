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

    List<CreneauDto> creneauxReserves();

    List<ReservationCandidatDto> mesReservations();

    List<ReservationMoniteurDto> planningMoniteur();

    ReservationDto detail(Integer id);

    byte[] voucher(Integer id);

    TarifDto tarif(String duree);

    ReservationCreeDto reserver(ReservationRequest request);

    ReservationDto modifier(Integer id, ReservationRequest request);

    SeanceValidationService.Resultat validerPresence(ValidationRequest request);
}
