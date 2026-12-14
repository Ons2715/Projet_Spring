package tn.fst.autoecole1.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.fst.autoecole1.Entity.Enum.StatutRemboursement;
import tn.fst.autoecole1.Entity.Remboursement;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface RemboursementRepository extends JpaRepository<Remboursement, Integer> {

    Optional<Remboursement> findByAnnulationId(Integer annulationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Remboursement r where r.id = :id")
    Optional<Remboursement> findByIdForUpdate(@Param("id") Integer id);

    /** Montant déjà remboursé ou en cours de remboursement pour un paiement (hors échecs). */
    @Query("select coalesce(sum(r.montant), 0) from Remboursement r "
            + "where r.paiement.id = :paiementId and r.statut <> :exclu")
    BigDecimal sumByPaiementIdAndStatutNot(@Param("paiementId") Integer paiementId,
                                           @Param("exclu") StatutRemboursement exclu);

    @Query("select coalesce(sum(r.montant), 0) from Remboursement r "
            + "where r.paiement.id = :paiementId and r.statut = :statut")
    BigDecimal sumByPaiementIdAndStatut(@Param("paiementId") Integer paiementId,
                                        @Param("statut") StatutRemboursement statut);

    @Query("select r from Remboursement r join fetch r.annulation a join fetch a.reservation res "
            + "join fetch res.eleve e join fetch e.utilisateur join fetch r.paiement "
            + "order by r.dateDemande desc")
    List<Remboursement> findAllDetailles();

    @Query("select r from Remboursement r join fetch r.annulation a join fetch a.reservation res "
            + "join fetch r.paiement where res.eleve.id = :eleveId order by r.dateDemande desc")
    List<Remboursement> findByEleveId(@Param("eleveId") Integer eleveId);
}
