package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Reservation;

public interface VoucherPdfService {

    byte[] generate(Reservation reservation);
}