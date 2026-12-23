package tn.fst.autoecole1.repository;



import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.Entity.Enum.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer> {
    Optional<Utilisateur> findByEmail(String email);
    boolean existsByEmail(String email);
    List<Utilisateur> findByRole(Role role);

    /** Utilisateurs d'un rôle, filtrés sur le nom ou l'email, page par page. */
    @Query("SELECT u FROM Utilisateur u WHERE u.role = :role AND (:q = '' "
            + "OR LOWER(u.nom) LIKE LOWER(CONCAT('%', :q, '%')) "
            + "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<Utilisateur> rechercherParRole(@Param("role") Role role, @Param("q") String q, Pageable pageable);
}
