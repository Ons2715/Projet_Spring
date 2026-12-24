package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import tn.fst.autoecole1.mapper.FinanceMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Notification;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.NotificationRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final FinanceMapper mapper;
    private final Clock clock;

    public NotificationServiceImpl(NotificationRepository notificationRepository, FinanceMapper mapper, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.mapper = mapper;
        this.clock = clock;
    }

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

    @Transactional(readOnly = true)
    @Override
    public List<NotificationDto> mesNotifications(Integer utilisateurId) {
        return notificationRepository.findTop50ByUtilisateurIdOrderByDateCreationDesc(utilisateurId)
                .stream().map(mapper::toDto).toList();
    }

    @Transactional
    @Override
    public void marquerLue(Integer utilisateurId, Integer notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException("Notification introuvable.", HttpStatus.NOT_FOUND));
        if (!notification.getUtilisateur().getId().equals(utilisateurId)) {
            throw new BusinessException("Cette notification ne vous appartient pas.", HttpStatus.FORBIDDEN);
        }
        notification.setLue(true);
    }
}