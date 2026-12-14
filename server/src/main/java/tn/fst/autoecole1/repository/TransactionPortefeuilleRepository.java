package tn.fst.autoecole1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fst.autoecole1.Entity.TransactionPortefeuille;

import java.util.List;

public interface TransactionPortefeuilleRepository extends JpaRepository<TransactionPortefeuille, Integer> {

    boolean existsByAnnulationId(Integer annulationId);

    List<TransactionPortefeuille> findByPortefeuilleIdOrderByDateTransactionDescIdDesc(Integer portefeuilleId);
}
