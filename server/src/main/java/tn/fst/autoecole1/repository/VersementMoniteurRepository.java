package tn.fst.autoecole1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.fst.autoecole1.Entity.VersementMoniteur;

import java.util.List;

public interface VersementMoniteurRepository extends JpaRepository<VersementMoniteur, Integer> {

    boolean existsByReference(String reference);

    List<VersementMoniteur> findByMoniteurIdOrderByDateVersementDesc(Integer moniteurId);

    @Query("select v from VersementMoniteur v join fetch v.moniteur m join fetch m.utilisateur "
            + "join fetch v.enregistrePar order by v.dateVersement desc")
    List<VersementMoniteur> findAllDetailles();
}
