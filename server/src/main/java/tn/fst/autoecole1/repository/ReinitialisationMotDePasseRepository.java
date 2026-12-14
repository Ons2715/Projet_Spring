package tn.fst.autoecole1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.fst.autoecole1.Entity.ReinitialisationMotDePasse;

import java.util.Optional;

public interface ReinitialisationMotDePasseRepository extends JpaRepository<ReinitialisationMotDePasse, Integer> {

    /** Dernière demande encore utilisable pour cet utilisateur. */
    Optional<ReinitialisationMotDePasse> findFirstByUtilisateurIdAndUtiliseFalseOrderByDateCreationDesc(Integer utilisateurId);

    /** Invalide toutes les demandes en cours (nouvelle demande ou mot de passe changé). */
    @Modifying
    @Query("update ReinitialisationMotDePasse r set r.utilise = true where r.utilisateur.id = :id and r.utilise = false")
    int invaliderPourUtilisateur(@Param("id") Integer utilisateurId);
}
