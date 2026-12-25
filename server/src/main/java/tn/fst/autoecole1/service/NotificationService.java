package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;

public interface NotificationService {

    /** Crée une notification pour un utilisateur ; reservationId est null si elle ne concerne aucune réservation. */
    void notifier(Utilisateur destinataire, String titre, String message, Integer reservationId);

    /** Notifications de l'utilisateur connecté, les plus récentes d'abord. */
    List<NotificationDto> mesNotifications();

    /** Marque comme lue une notification de l'utilisateur connecté. */
    void marquerLue(Integer notificationId);
}
