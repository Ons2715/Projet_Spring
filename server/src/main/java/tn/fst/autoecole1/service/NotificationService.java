package tn.fst.autoecole1.service;

import java.util.List;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;

public interface NotificationService {

    void notifier(Utilisateur destinataire, String titre, String message, Integer reservationId);

    List<NotificationDto> mesNotifications();

    void marquerLue(Integer notificationId);
}
