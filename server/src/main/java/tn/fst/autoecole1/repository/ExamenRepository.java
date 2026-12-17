package tn.fst.autoecole1.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.fst.autoecole1.Entity.Enum.StatutExamen;
import tn.fst.autoecole1.Entity.Enum.TypeExamen;
import tn.fst.autoecole1.Entity.Examen;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ExamenRepository extends JpaRepository<Examen, Integer> {
    List<Examen> findByStatutOrderByDateExamen(StatutExamen statut);

    List<Examen> findByTypeExamenAndStatutAndDateExamenAfterOrderByDateExamen(
            TypeExamen typeExamen, StatutExamen statut, LocalDateTime date);

    /** Verrou en écriture : sérialise l'attribution des places d'une session. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Examen e where e.id = :id")
    Optional<Examen> findByIdForUpdate(@Param("id") Integer id);
}
