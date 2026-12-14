package tn.fst.autoecole1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fst.autoecole1.Entity.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    List<Notification> findTop50ByUtilisateurIdOrderByDateCreationDesc(Integer utilisateurId);
}
