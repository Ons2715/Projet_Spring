package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.*;
import tn.fst.autoecole1.repository.*;
import java.util.*;

public interface PortefeuilleService {

    void crediterIndemnite(Annulation annulation);

    VersementDto enregistrerVersement(Utilisateur admin, Integer moniteurId, VersementRequest request);

    PortefeuilleDetail detail(Integer moniteurId);

    List<PortefeuilleDto> tous();

    List<VersementDto> tousLesVersements();
}
