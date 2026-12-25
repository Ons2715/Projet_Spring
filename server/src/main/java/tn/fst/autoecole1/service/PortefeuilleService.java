package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.*;
import tn.fst.autoecole1.repository.*;
import java.util.*;

public interface PortefeuilleService {

    /** Crédite l'indemnité d'une annulation sur le portefeuille du moniteur concerné. */
    void crediterIndemnite(Annulation annulation);

    /** Enregistre un versement réel à un moniteur et le déduit de son solde. */
    VersementDto enregistrerVersement(Utilisateur admin, Integer moniteurId, VersementRequest request);

    /** Solde, transactions, indemnités et versements d'un moniteur. */
    PortefeuilleDetail detail(Integer moniteurId);

    /** Portefeuilles de tous les moniteurs. */
    List<PortefeuilleDto> tous();

    /** Tous les versements faits aux moniteurs. */
    List<VersementDto> tousLesVersements();
}
