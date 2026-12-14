package tn.fst.autoecole1.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.fst.autoecole1.Entity.PortefeuilleMoniteur;

import java.util.List;
import java.util.Optional;

public interface PortefeuilleMoniteurRepository extends JpaRepository<PortefeuilleMoniteur, Integer> {

    Optional<PortefeuilleMoniteur> findByMoniteurId(Integer moniteurId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PortefeuilleMoniteur p where p.moniteur.id = :moniteurId")
    Optional<PortefeuilleMoniteur> findByMoniteurIdForUpdate(@Param("moniteurId") Integer moniteurId);

    @Query("select p from PortefeuilleMoniteur p join fetch p.moniteur m join fetch m.utilisateur")
    List<PortefeuilleMoniteur> findAllAvecMoniteur();
}
