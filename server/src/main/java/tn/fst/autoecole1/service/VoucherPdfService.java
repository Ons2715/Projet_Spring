package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Reservation;

public interface VoucherPdfService {

    /** Génère le voucher PDF d'une réservation. */
    byte[] generate(Reservation reservation);
}