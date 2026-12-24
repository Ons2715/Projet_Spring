package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Notification;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.FinanceMapper;
import tn.fst.autoecole1.repository.NotificationRepository;

import java.time.Clock;
import java.time.LocalDateTime;
=======
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
import java.util.List;

public interface NotificationService {

<<<<<<< HEAD
    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUser;
    private final Clock clock;
    private final FinanceMapper mapper;

    public NotificationService(NotificationRepository notificationRepository, CurrentUserService currentUser,
                               Clock clock,
                               FinanceMapper mapper) {
        this.notificationRepository = notificationRepository;
        this.currentUser = currentUser;
        this.clock = clock;
        this.mapper = mapper;
    }

    @Transactional
    public void notifier(Utilisateur destinataire, String titre, String message, Integer reservationId) {
        if (destinataire == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUtilisateur(destinataire);
        notification.setTitre(titre);
        notification.setMessage(message);
        notification.setReservationId(reservationId);
        notification.setLue(false);
        notification.setDateCreation(LocalDateTime.now(clock));
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> mesNotifications() {
        return notificationRepository
                .findTop50ByUtilisateurIdOrderByDateCreationDesc(currentUser.requireUser().getId())
                .stream().map(mapper::toDto).toList();
    }

    @Transactional
    public void marquerLue(Integer notificationId) {
        Integer utilisateurId = currentUser.requireUser().getId();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException("Notification introuvable.", HttpStatus.NOT_FOUND));
        if (!notification.getUtilisateur().getId().equals(utilisateurId)) {
            throw new BusinessException("Cette notification ne vous appartient pas.", HttpStatus.FORBIDDEN);
        }
        notification.setLue(true);
    }
}
=======
    void notifier(Utilisateur destinataire, String titre, String message, Integer reservationId);

    List<NotificationDto> mesNotifications(Integer utilisateurId);

    void marquerLue(Integer utilisateurId, Integer notificationId);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
