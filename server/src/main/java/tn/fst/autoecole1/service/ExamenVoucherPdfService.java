package tn.fst.autoecole1.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import static tn.fst.autoecole1.service.VoucherPdfService.*;

public interface ExamenVoucherPdfService {

    byte[] generate(InscriptionExamen inscription);
}