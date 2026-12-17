package tn.fst.autoecole1.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.fst.autoecole1.Entity.InscriptionExamen;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InscriptionExamenRepository extends JpaRepository<InscriptionExamen, Integer> {
    long countByExamenId(Integer examenId);
    boolean existsByEleveIdAndExamenId(Integer eleveId, Integer examenId);
    List<InscriptionExamen> findByEleveId(Integer eleveId);
    List<InscriptionExamen> findByExamenId(Integer examenId);

    /** Verrou en écriture : une réponse manuelle et l'expiration automatique ne peuvent pas se croiser. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InscriptionExamen i where i.id = :id")
    Optional<InscriptionExamen> findByIdForUpdate(@Param("id") Integer id);

    /**
     * Places occupées par session. Une demande refusée, expirée, ou dont la date limite est dépassée
     * (la tâche planifiée ne l'a pas encore traitée) ne retient plus de place.
     */
    @Query("""
            select i.examen.id as examenId, count(i) as total
            from InscriptionExamen i
            where i.examen.id in :examenIds
              and i.statut not in (tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen.refusee,
                                   tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen.expiree)
              and (i.statut <> tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen.en_attente
                   or i.dateLimiteReponse >= :maintenant)
            group by i.examen.id
            """)
    List<PlacesOccupees> compterPlacesOccupees(@Param("examenIds") List<Integer> examenIds,
                                               @Param("maintenant") LocalDateTime maintenant);

    @Query("""
            select i.id from InscriptionExamen i
            where i.statut = tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen.en_attente
              and i.dateLimiteReponse < :maintenant
            order by i.dateLimiteReponse
            """)
    List<Integer> findIdsDemandesDepassees(@Param("maintenant") LocalDateTime maintenant);

    @Query("""
            select i.id from InscriptionExamen i
            where i.eleve.id = :eleveId
              and i.statut = tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen.en_attente
              and i.dateLimiteReponse < :maintenant
            """)
    List<Integer> findIdsDemandesDepasseesDuCandidat(@Param("eleveId") Integer eleveId,
                                                     @Param("maintenant") LocalDateTime maintenant);

    @Query("""
            select i.id from InscriptionExamen i
            where i.examen.id = :examenId
              and i.statut = tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen.en_attente
            order by i.id
            """)
    List<Integer> findIdsDemandesEnAttente(@Param("examenId") Integer examenId);

    @Query("""
            select i from InscriptionExamen i
            join fetch i.examen join fetch i.eleve e join fetch e.utilisateur
            where i.statut = tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen.en_attente
              and i.dateLimiteReponse >= :maintenant
            order by i.dateLimiteReponse, i.id
            """)
    List<InscriptionExamen> findDemandesEnAttente(@Param("maintenant") LocalDateTime maintenant);

    @Query("""
            select i from InscriptionExamen i
            join fetch i.examen x join fetch i.eleve e join fetch e.utilisateur
            where e.id = :eleveId
            order by x.dateExamen desc
            """)
    List<InscriptionExamen> findDetailleesDuCandidat(@Param("eleveId") Integer eleveId);

    interface PlacesOccupees {
        Integer getExamenId();
        Long getTotal();
    }
}
