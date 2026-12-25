package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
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
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUser;
    private final Clock clock;
    private final FinanceMapper mapper;

    public NotificationServiceImpl(NotificationRepository notificationRepository, CurrentUserService currentUser,
                               Clock clock,
                               FinanceMapper mapper) {
        this.notificationRepository = notificationRepository;
        this.currentUser = currentUser;
        this.clock = clock;
        this.mapper = mapper;
    }

    /** Enregistre une notification non lue ; ne fait rien s'il n'y a pas de destinataire. */
    @Transactional
    @Override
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

    /** Les 50 dernières notifications de l'utilisateur connecté. */
    @Transactional(readOnly = true)
    @Override
    public List<NotificationDto> mesNotifications() {
        return notificationRepository
                .findTop50ByUtilisateurIdOrderByDateCreationDesc(currentUser.requireUser().getId())
                .stream().map(mapper::toDto).toList();
    }

    /** Vérifie que la notification appartient à l'utilisateur connecté avant de la marquer comme lue. */
    @Transactional
    @Override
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
