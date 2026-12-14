package tn.fst.autoecole1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.fst.autoecole1.Entity.Annulation;

import java.util.List;
import java.util.Optional;

public interface AnnulationRepository extends JpaRepository<Annulation, Integer> {

    boolean existsByReservationId(Integer reservationId);

    Optional<Annulation> findByReservationId(Integer reservationId);

    @Query("select a from Annulation a join fetch a.reservation r join fetch r.eleve e join fetch e.utilisateur "
            + "join fetch r.moniteur m join fetch m.utilisateur join fetch a.auteur "
            + "order by a.dateAnnulation desc")
    List<Annulation> findAllDetaillees();

    @Query("select a from Annulation a join fetch a.reservation r join fetch r.moniteur m join fetch m.utilisateur "
            + "join fetch a.auteur where r.eleve.id = :eleveId order by a.dateAnnulation desc")
    List<Annulation> findByEleveId(@Param("eleveId") Integer eleveId);

    @Query("select a from Annulation a join fetch a.reservation r join fetch r.eleve e join fetch e.utilisateur "
            + "join fetch a.auteur where r.moniteur.id = :moniteurId order by a.dateAnnulation desc")
    List<Annulation> findByMoniteurId(@Param("moniteurId") Integer moniteurId);
}
